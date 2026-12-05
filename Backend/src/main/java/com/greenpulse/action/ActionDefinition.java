package com.greenpulse.action;

import java.math.BigDecimal;

public record ActionDefinition(
        String id,
        String name,
        String icon,
        String description,
        int pointsPerUnit,
        BigDecimal co2KgPerUnit,
        String unitLabel
) implements CampusAction {
}
