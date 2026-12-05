package com.greenpulse.account;

import java.time.Instant;

public record UserProfile(Long id, String name, String email, Instant joinedAt) {
    public static UserProfile from(UserAccount account) {
        return new UserProfile(account.getId(), account.getName(), account.getEmail(), account.getJoinedAt());
    }
}
