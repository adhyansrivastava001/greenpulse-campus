package com.greenpulse.impact;

import com.greenpulse.account.AuthService;
import com.greenpulse.account.UserAccount;
import com.greenpulse.account.UserAccountRepository;
import com.greenpulse.account.UserProfile;
import com.greenpulse.action.ActionCatalog;
import com.greenpulse.action.CampusAction;
import com.greenpulse.impact.ImpactDtos.ActivityView;
import com.greenpulse.impact.ImpactDtos.Dashboard;
import com.greenpulse.impact.ImpactDtos.Leaderboard;
import com.greenpulse.impact.ImpactDtos.LeaderboardEntry;
import com.greenpulse.impact.ImpactRequests.LogAction;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ImpactService {
    private final ImpactEntryRepository entries;
    private final UserAccountRepository users;
    private final AuthService authService;
    private final ActionCatalog actionCatalog;

    public ImpactService(
            ImpactEntryRepository entries,
            UserAccountRepository users,
            AuthService authService,
            ActionCatalog actionCatalog
    ) {
        this.entries = entries;
        this.users = users;
        this.authService = authService;
        this.actionCatalog = actionCatalog;
    }

    @Transactional
    public ActivityView log(HttpSession session, LogAction request) {
        UserAccount user = authService.requireCurrentUser(session);
        if (request.date().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Action date cannot be in the future.");
        }
        CampusAction action = actionCatalog.getAction(request.actionId());
        BigDecimal impact = action.impactFor(request.quantity()).setScale(2, RoundingMode.HALF_UP);
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        ImpactEntry entry = entries.save(new ImpactEntry(
                user, action.id(), action.name(), action.icon(), request.quantity(),
                action.pointsFor(request.quantity()), impact, request.date(), note));
        return ActivityView.from(entry, action.unitLabel());
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard(HttpSession session) {
        UserAccount user = authService.requireCurrentUser(session);
        List<ImpactEntry> allEntries = entries.findByUser_Id(user.getId());
        List<ImpactEntry> recent = entries.findByUser_IdOrderByActionDateDescCreatedAtDesc(user.getId());
        long points = allEntries.stream().mapToLong(ImpactEntry::getPoints).sum();
        BigDecimal impact = allEntries.stream()
                .map(ImpactEntry::getCo2SavedKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new Dashboard(
                UserProfile.from(user), points, impact, allEntries.size(), calculateStreak(allEntries),
                recent.stream().limit(5).map(this::toActivityView).toList());
    }

    @Transactional(readOnly = true)
    public List<ActivityView> history(HttpSession session) {
        UserAccount user = authService.requireCurrentUser(session);
        return entries.findByUser_IdOrderByActionDateDescCreatedAtDesc(user.getId())
                .stream().map(this::toActivityView).toList();
    }

    @Transactional(readOnly = true)
    public Leaderboard leaderboard(HttpSession session) {
        UserAccount currentUser = authService.requireCurrentUser(session);
        List<LeaderboardEntry> all = users.findAll().stream()
                .map(user -> createLeaderboardEntry(user, entries.findByUser_Id(user.getId())))
                .sorted(Comparator.comparingLong(LeaderboardEntry::totalPoints).reversed()
                        .thenComparing(LeaderboardEntry::co2SavedKg, Comparator.reverseOrder())
                        .thenComparing(LeaderboardEntry::name, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<LeaderboardEntry> ranked = new ArrayList<>();
        for (int index = 0; index < all.size(); index++) {
            LeaderboardEntry entry = all.get(index);
            ranked.add(new LeaderboardEntry(index + 1, entry.userId(), entry.name(),
                    entry.totalPoints(), entry.co2SavedKg(), entry.actionCount()));
        }
        int currentRank = ranked.stream()
                .filter(entry -> entry.userId().equals(currentUser.getId()))
                .mapToInt(LeaderboardEntry::rank)
                .findFirst()
                .orElse(0);

        List<LeaderboardEntry> visible = new ArrayList<>(ranked.stream().limit(20).toList());
        if (currentRank > 20) {
            ranked.stream().filter(entry -> entry.userId().equals(currentUser.getId()))
                    .findFirst().ifPresent(visible::add);
        }
        return new Leaderboard(visible, currentRank, currentUser.getId(), Instant.now());
    }

    private LeaderboardEntry createLeaderboardEntry(UserAccount user, List<ImpactEntry> userEntries) {
        long points = userEntries.stream().mapToLong(ImpactEntry::getPoints).sum();
        BigDecimal impact = userEntries.stream().map(ImpactEntry::getCo2SavedKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        return new LeaderboardEntry(0, user.getId(), user.getName(), points, impact, userEntries.size());
    }

    private ActivityView toActivityView(ImpactEntry entry) {
        String unit = actionCatalog.getActions().stream()
                .filter(action -> action.id().equals(entry.getActionId()))
                .map(CampusAction::unitLabel)
                .findFirst()
                .orElse("action");
        return ActivityView.from(entry, unit);
    }

    private int calculateStreak(List<ImpactEntry> userEntries) {
        Set<LocalDate> activeDates = new HashSet<>();
        userEntries.forEach(entry -> activeDates.add(entry.getActionDate()));
        LocalDate currentDate = LocalDate.now();
        if (!activeDates.contains(currentDate)) {
            currentDate = currentDate.minusDays(1);
        }
        int streak = 0;
        while (activeDates.contains(currentDate)) {
            streak++;
            currentDate = currentDate.minusDays(1);
        }
        return streak;
    }
}
