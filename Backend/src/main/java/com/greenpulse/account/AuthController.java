package com.greenpulse.account;

import com.greenpulse.account.AuthRequests.Login;
import com.greenpulse.account.AuthRequests.Register;
import com.greenpulse.account.AuthRequests.UpdateProfile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    public UserProfile register(@Valid @RequestBody Register request, HttpServletRequest servletRequest) {
        return authService.register(request, servletRequest);
    }

    @PostMapping("/auth/login")
    public UserProfile login(@Valid @RequestBody Login request, HttpServletRequest servletRequest) {
        return authService.login(request, servletRequest);
    }

    @GetMapping("/auth/me")
    public UserProfile currentUser(HttpSession session) {
        return UserProfile.from(authService.requireCurrentUser(session));
    }

    @PostMapping("/auth/logout")
    public void logout(HttpSession session) {
        authService.logout(session);
    }

    @GetMapping("/profile")
    public UserProfile profile(HttpSession session) {
        return UserProfile.from(authService.requireCurrentUser(session));
    }

    @PutMapping("/profile")
    public UserProfile updateProfile(@Valid @RequestBody UpdateProfile request, HttpSession session) {
        return authService.updateName(session, request.name());
    }
}
