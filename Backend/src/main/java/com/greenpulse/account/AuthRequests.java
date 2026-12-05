package com.greenpulse.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthRequests {
    private AuthRequests() {
    }

    public record Register(
            @NotBlank @Size(max = 60) String name,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 8, max = 72) String password
    ) {
    }

    public record Login(
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(max = 72) String password
    ) {
    }

    public record UpdateProfile(@NotBlank @Size(max = 60) String name) {
    }
}
