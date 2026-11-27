package com.eduflow.subscription;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlanFeatureAccessFilterTest {
    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deniesDirectApiRequestsWhenAnActivePlanDisablesTheFeature() throws Exception {
        SubscriptionEntitlementService entitlements = mock(SubscriptionEntitlementService.class);
        when(entitlements.isFeatureEnabled(4L, PlanFeature.ATTENDANCE)).thenReturn(false);
        setSchoolAuthentication(4L);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/api/attendance");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        new PlanFeatureAccessFilter(entitlements).doFilter(request, response, chain);

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("Attendance is not included"));
        verify(entitlements).isFeatureEnabled(4L, PlanFeature.ATTENDANCE);
    }

    @Test
    void letsRequestsContinueWhenThePlanIncludesTheFeature() throws Exception {
        SubscriptionEntitlementService entitlements = mock(SubscriptionEntitlementService.class);
        when(entitlements.isFeatureEnabled(4L, PlanFeature.FEE_MANAGEMENT)).thenReturn(true);
        setSchoolAuthentication(4L);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath("/api/fees");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        new PlanFeatureAccessFilter(entitlements).doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
    }

    private static void setSchoolAuthentication(Long schoolId) {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("schoolId", schoolId)
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                jwt, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }
}
