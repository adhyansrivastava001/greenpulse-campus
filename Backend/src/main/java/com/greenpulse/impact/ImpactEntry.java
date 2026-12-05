package com.greenpulse.impact;

import com.greenpulse.account.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "impact_entries")
public class ImpactEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(nullable = false, length = 50)
    private String actionId;

    @Column(nullable = false, length = 100)
    private String actionName;

    @Column(nullable = false, length = 8)
    private String icon;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private int points;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal co2SavedKg;

    @Column(nullable = false)
    private LocalDate actionDate;

    @Column(length = 240)
    private String note;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected ImpactEntry() {
    }

    public ImpactEntry(
            UserAccount user,
            String actionId,
            String actionName,
            String icon,
            int quantity,
            int points,
            BigDecimal co2SavedKg,
            LocalDate actionDate,
            String note
    ) {
        this.user = user;
        this.actionId = actionId;
        this.actionName = actionName;
        this.icon = icon;
        this.quantity = quantity;
        this.points = points;
        this.co2SavedKg = co2SavedKg;
        this.actionDate = actionDate;
        this.note = note;
    }

    @PrePersist
    private void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UserAccount getUser() {
        return user;
    }

    public String getActionId() {
        return actionId;
    }

    public String getActionName() {
        return actionName;
    }

    public String getIcon() {
        return icon;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getPoints() {
        return points;
    }

    public BigDecimal getCo2SavedKg() {
        return co2SavedKg;
    }

    public LocalDate getActionDate() {
        return actionDate;
    }

    public String getNote() {
        return note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
