package com.greenpulse.action;

import com.greenpulse.account.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/actions")
public class ActionController {
    private final ActionCatalog actionCatalog;
    private final AuthService authService;

    public ActionController(ActionCatalog actionCatalog, AuthService authService) {
        this.actionCatalog = actionCatalog;
        this.authService = authService;
    }

    @GetMapping
    public List<CampusAction> getActions(HttpSession session) {
        authService.requireCurrentUser(session);
        return actionCatalog.getActions();
    }
}
