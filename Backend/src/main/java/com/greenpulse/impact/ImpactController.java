package com.greenpulse.impact;

import com.greenpulse.impact.ImpactDtos.ActivityView;
import com.greenpulse.impact.ImpactDtos.Dashboard;
import com.greenpulse.impact.ImpactDtos.Leaderboard;
import com.greenpulse.impact.ImpactRequests.LogAction;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ImpactController {
    private final ImpactService impactService;

    public ImpactController(ImpactService impactService) {
        this.impactService = impactService;
    }

    @GetMapping("/dashboard")
    public Dashboard dashboard(HttpSession session) {
        return impactService.dashboard(session);
    }

    @GetMapping("/activities")
    public List<ActivityView> history(HttpSession session) {
        return impactService.history(session);
    }

    @PostMapping("/activities")
    public ActivityView log(@Valid @RequestBody LogAction request, HttpSession session) {
        return impactService.log(session, request);
    }

    @GetMapping("/leaderboard")
    public Leaderboard leaderboard(HttpSession session) {
        return impactService.leaderboard(session);
    }
}
