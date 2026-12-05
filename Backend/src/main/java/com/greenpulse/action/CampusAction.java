package com.greenpulse.action;

import java.math.BigDecimal;

public interface CampusAction {
    String id();

    String name();

    String icon();

    String description();

    int pointsPerUnit();

    BigDecimal co2KgPerUnit();

    String unitLabel();

    default int pointsFor(int quantity) {
        return Math.multiplyExact(pointsPerUnit(), quantity);
    }

    default BigDecimal impactFor(int quantity) {
        return co2KgPerUnit().multiply(BigDecimal.valueOf(quantity));
    }
}
