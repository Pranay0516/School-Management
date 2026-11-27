package com.eduflow.subscription;

import com.eduflow.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

public class PlanFeatureAccessFilter extends OncePerRequestFilter {
    private static final Map<String, PlanFeature> FEATURED_API_ROOTS = Map.of(
            "/api/attendance", PlanFeature.ATTENDANCE,
            "/api/examinations", PlanFeature.EXAM_MANAGEMENT,
            "/api/exam-papers", PlanFeature.EXAM_MANAGEMENT,
            "/api/fees", PlanFeature.FEE_MANAGEMENT,
            "/api/students", PlanFeature.STUDENT_MANAGEMENT,
            "/api/teachers", PlanFeature.STAFF_MANAGEMENT,
            "/api/leaves", PlanFeature.STAFF_MANAGEMENT,
            "/api/v1/admin/departments", PlanFeature.STAFF_MANAGEMENT);

    private final SubscriptionEntitlementService entitlements;

    public PlanFeatureAccessFilter(SubscriptionEntitlementService entitlements) {
        this.entitlements = entitlements;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getServletPath();
        PlanFeature feature = FEATURED_API_ROOTS.entrySet().stream()
                .filter(entry -> path.equals(entry.getKey()) || path.startsWith(entry.getKey() + "/"))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
        Long schoolId = TenantContext.currentSchoolId();
        if (feature != null && schoolId != null && !entitlements.isFeatureEnabled(schoolId, feature)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"status\":403,\"error\":\"Forbidden\",\"message\":\""
                    + feature.label() + " is not included in this school's active plan.\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
