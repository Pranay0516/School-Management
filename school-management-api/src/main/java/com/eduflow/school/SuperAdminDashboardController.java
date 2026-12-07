package com.eduflow.school;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/super-admin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminDashboardController {
    private final SuperAdminDashboardService dashboard;

    public SuperAdminDashboardController(SuperAdminDashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public SuperAdminDashboardService.DashboardOverview overview() {
        return dashboard.overview();
    }
}
