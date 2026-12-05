package com.greenpulse.account;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {
    public static final String SESSION_USER_ID = "greenpulse.userId";
    public static final String DEMO_EMAIL = "demo@greenpulse.edu";
    public static final String DEMO_PASSWORD = "GreenPulse17!";

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserAccountRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserProfile register(AuthRequests.Register request, HttpServletRequest servletRequest) {
        String email = normalizeEmail(request.email());
        validatePasswordLength(request.password());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        UserAccount account = new UserAccount(
                request.name().trim(), email, passwordEncoder.encode(request.password()));
        try {
            users.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        signIn(account, servletRequest);
        return UserProfile.from(account);
    }

    @Transactional
    public UserProfile login(AuthRequests.Login request, HttpServletRequest servletRequest) {
        String email = normalizeEmail(request.email());
        validatePasswordLength(request.password());
        UserAccount account = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        signIn(account, servletRequest);
        return UserProfile.from(account);
    }

    @Transactional(readOnly = true)
    public UserAccount requireCurrentUser(HttpSession session) {
        Object value = session.getAttribute(SESSION_USER_ID);
        if (!(value instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in to continue.");
        }
        return users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in to continue."));
    }

    @Transactional
    public UserProfile updateName(HttpSession session, String requestedName) {
        String name = requestedName == null ? "" : requestedName.trim();
        if (name.isEmpty() || name.length() > 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must be between 1 and 60 characters.");
        }
        UserAccount account = requireCurrentUser(session);
        account.updateName(name);
        return UserProfile.from(account);
    }

    public void logout(HttpSession session) {
        session.invalidate();
    }

    @Transactional
    public boolean ensureDemoAccount() {
        if (users.existsByEmailIgnoreCase(DEMO_EMAIL)) {
            return false;
        }
        users.saveAndFlush(new UserAccount(
                "GreenPulse Demo", DEMO_EMAIL, passwordEncoder.encode(DEMO_PASSWORD)));
        return true;
    }

    @Transactional(readOnly = true)
    public UserAccount findDemoAccount() {
        return users.findByEmailIgnoreCase(DEMO_EMAIL)
                .orElseThrow(() -> new IllegalStateException("Demo account was not created."));
    }

    private void signIn(UserAccount account, HttpServletRequest servletRequest) {
        HttpSession session = servletRequest.getSession(false);
        if (session == null) {
            session = servletRequest.getSession(true);
        } else {
            servletRequest.changeSessionId();
        }
        session.setAttribute(SESSION_USER_ID, account.getId());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 bytes.");
        }
    }
}
