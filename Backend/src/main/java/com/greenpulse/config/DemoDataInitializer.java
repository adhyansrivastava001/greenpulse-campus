package com.greenpulse.config;

import com.greenpulse.account.AuthService;
import com.greenpulse.action.ActionCatalog;
import com.greenpulse.action.CampusAction;
import com.greenpulse.impact.ImpactEntry;
import com.greenpulse.impact.ImpactEntryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
public class DemoDataInitializer implements CommandLineRunner {
    private final AuthService authService;
    private final ActionCatalog actionCatalog;
    private final ImpactEntryRepository entries;

    public DemoDataInitializer(
            AuthService authService,
            ActionCatalog actionCatalog,
            ImpactEntryRepository entries
    ) {
        this.authService = authService;
        this.actionCatalog = actionCatalog;
        this.entries = entries;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!authService.ensureDemoAccount()) {
            return;
        }
        var demo = authService.findDemoAccount();
        seedAction(demo, "bike-commute", 1, LocalDate.now().minusDays(2), "Cycled to the library");
        seedAction(demo, "bottle-refill", 2, LocalDate.now().minusDays(1), "Refilled between classes");
        seedAction(demo, "waste-sort", 1, LocalDate.now(), "Sorted lunch packaging");
    }

    private void seedAction(com.greenpulse.account.UserAccount user, String id, int quantity, LocalDate date, String note) {
        CampusAction action = actionCatalog.getAction(id);
        entries.save(new ImpactEntry(
                user, action.id(), action.name(), action.icon(), quantity, action.pointsFor(quantity),
                action.impactFor(quantity).setScale(2, java.math.RoundingMode.HALF_UP), date, note));
    }
}
