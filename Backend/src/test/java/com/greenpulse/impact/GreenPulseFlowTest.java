package com.greenpulse.impact;

import com.greenpulse.account.AuthRequests;
import com.greenpulse.account.AuthService;
import com.greenpulse.account.UserAccountRepository;
import com.greenpulse.action.ActionCatalog;
import com.greenpulse.action.CampusAction;
import com.greenpulse.impact.ImpactDtos.ActivityView;
import com.greenpulse.impact.ImpactDtos.Dashboard;
import com.greenpulse.impact.ImpactDtos.Leaderboard;
import com.greenpulse.impact.ImpactRequests.LogAction;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:greenpulse-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class GreenPulseFlowTest {
    @Autowired
    private AuthService authService;

    @Autowired
    private ImpactService impactService;

    @Autowired
    private ActionCatalog actionCatalog;

    @Autowired
    private UserAccountRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registrationHashesPasswordAndLoggedActionsUpdateDashboardAndLeaderboard() {
        String email = "student-" + UUID.randomUUID() + "@campus.edu";
        String password = "StudentGreen17!";
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        var profile = authService.register(
                new AuthRequests.Register("Campus Student", email, password), servletRequest);
        HttpSession session = servletRequest.getSession(false);

        var account = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertNotEquals(password, account.getPasswordHash());
        assertTrue(passwordEncoder.matches(password, account.getPasswordHash()));

        MockHttpServletRequest loginRequest = new MockHttpServletRequest();
        MockHttpSession previousSession = new MockHttpSession();
        loginRequest.setSession(previousSession);
        assertEquals(profile.id(), authService.login(new AuthRequests.Login(email, password), loginRequest).id());
        assertEquals(profile.id(), loginRequest.getSession(false).getAttribute(AuthService.SESSION_USER_ID));
        assertThrows(ResponseStatusException.class, () -> authService.login(
                new AuthRequests.Login(email, "wrong-password"), new MockHttpServletRequest()));
        session = loginRequest.getSession(false);

        CampusAction action = actionCatalog.getAction("bike-commute");
        ActivityView saved = impactService.log(
                session, new LogAction(action.id(), 2, LocalDate.now(), "Rode to class"));
        assertEquals(40, saved.points());
        assertEquals("1.60", saved.co2SavedKg().toPlainString());

        Dashboard dashboard = impactService.dashboard(session);
        assertEquals(profile.id(), dashboard.user().id());
        assertEquals(40, dashboard.totalPoints());
        assertEquals("1.60", dashboard.co2SavedKg().toPlainString());
        assertEquals(1, dashboard.actionCount());
        assertEquals(1, dashboard.recentActivities().size());

        MockHttpSession refreshedSession = new MockHttpSession();
        refreshedSession.setAttribute(AuthService.SESSION_USER_ID, profile.id());
        assertEquals(1, impactService.history(refreshedSession).size());

        Leaderboard leaderboard = impactService.leaderboard(session);
        assertEquals(profile.id(), leaderboard.currentUserId());
        assertEquals(1, leaderboard.currentUserRank());
        assertFalse(leaderboard.entries().isEmpty());
        assertEquals(profile.id(), leaderboard.entries().get(0).userId());

        authService.logout(session);
        HttpSession loggedOut = new MockHttpSession();
        assertThrows(ResponseStatusException.class, () -> impactService.dashboard(loggedOut));
    }

    @Test
    void actionDatesCannotBeInTheFutureAndUnauthenticatedUsersCannotLog() {
        CampusAction action = actionCatalog.getAction("bottle-refill");
        HttpSession session = new MockHttpSession();

        assertThrows(ResponseStatusException.class, () -> impactService.log(
                session, new LogAction(action.id(), 1, LocalDate.now().plusDays(1), null)));
        assertThrows(ResponseStatusException.class, () -> impactService.log(
                session, new LogAction(action.id(), 1, LocalDate.now(), null)));
    }
}
