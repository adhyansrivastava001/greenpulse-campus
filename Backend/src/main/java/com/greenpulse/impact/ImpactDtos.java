package com.greenpulse.impact;

import com.greenpulse.account.UserProfile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;

public final class ImpactDtos {
    private ImpactDtos() {
    }

    public record ActivityView(
            Long id,
            String actionId,
            String actionName,
            String icon,
            int quantity,
            String unitLabel,
            int points,
            BigDecimal co2SavedKg,
            LocalDate actionDate,
            String note
    ) {
        public static ActivityView from(ImpactEntry entry, String unitLabel) {
            return new ActivityView(
                    entry.getId(), entry.getActionId(), entry.getActionName(), entry.getIcon(),
                    entry.getQuantity(), unitLabel, entry.getPoints(), entry.getCo2SavedKg(),
                    entry.getActionDate(), entry.getNote());
        }
    }

    public record Dashboard(
            UserProfile user,
            long totalPoints,
            BigDecimal co2SavedKg,
            long actionCount,
            int streak,
            List<ActivityView> recentActivities
    ) {
    }

    public record LeaderboardEntry(
            int rank,
            Long userId,
            String name,
            long totalPoints,
            BigDecimal co2SavedKg,
            long actionCount
    ) {
    }

    public record Leaderboard(
            List<LeaderboardEntry> entries,
            int currentUserRank,
            Long currentUserId,
            Instant updatedAt
    ) {
    }
}
