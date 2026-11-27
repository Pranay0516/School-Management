package com.eduflow.subscription;

import com.eduflow.school.School;
import com.eduflow.school.SchoolRepository;
import com.eduflow.subscription.SubscriptionDtos.AssignRequest;
import com.eduflow.subscription.SubscriptionDtos.CreateEnquiryRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {
    @Mock
    private SchoolRepository schools;

    @Mock
    private SchoolSubscriptionRepository subscriptions;

    @Mock
    private CustomPlanEnquiryRepository enquiries;

    private SubscriptionService service;
    private School school;

    @BeforeEach
    void setUp() {
        service = new SubscriptionService(schools, subscriptions, enquiries);
        school = new School("North School", "NORTH1", "Pune");
    }

    @Test
    void publishesConfiguredPlanPricesAndMinimumStudentCount() {
        var plans = service.listPlans();

        assertEquals(4, plans.size());
        assertEquals(new BigDecimal("50.00"), plans.getFirst().monthlyPricePerStudent());
        assertEquals(100, plans.getFirst().minimumStudents());
        assertNull(plans.getLast().monthlyPricePerStudent());
    }

    @Test
    void assignsPlanAsPendingAndReturnsTheMonthlyEstimate() {
        when(schools.findById(1L)).thenReturn(Optional.of(school));
        when(subscriptions.findBySchool_Id(1L)).thenReturn(Optional.empty());
        when(subscriptions.saveAndFlush(any(SchoolSubscription.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var assigned = service.assignPlan(1L, new AssignRequest(PlanCode.STANDARD, 120));

        assertEquals("North School", assigned.schoolName());
        assertEquals(PlanCode.STANDARD, assigned.planCode());
        assertEquals(SubscriptionStatus.PENDING, assigned.status());
        assertEquals(new BigDecimal("100.00"), assigned.monthlyPricePerStudent());
        assertEquals(new BigDecimal("12000.00"), assigned.estimatedMonthlyTotal());
    }

    @Test
    void preventsPlanAssignmentsBelowTheMinimum() {
        assertThrows(IllegalArgumentException.class,
                () -> new SchoolSubscription(school, PlanCode.BASIC, 99));
    }

    @Test
    void showsThePlanDefaultsAndAllowsSchoolSpecificFeatureOverrides() {
        var standard = service.listPlans().stream()
                .filter(plan -> plan.code() == PlanCode.STANDARD)
                .findFirst()
                .orElseThrow();
        assertTrue(standard.featureOptions().stream()
                .filter(feature -> feature.code() == PlanFeature.SMS_NOTIFICATIONS)
                .findFirst().orElseThrow().includedByDefault());

        SchoolSubscription subscription = new SchoolSubscription(school, PlanCode.STANDARD, 120);
        subscription.updateEntitlements(150, java.util.Set.of(
                PlanFeature.STUDENT_MANAGEMENT, PlanFeature.ATTENDANCE));
        when(subscriptions.findBySchool_Id(1L)).thenReturn(Optional.of(subscription));

        var updated = service.updateEntitlements(1L,
                new SubscriptionDtos.EntitlementsRequest(150,
                        java.util.Set.of(PlanFeature.STUDENT_MANAGEMENT, PlanFeature.ATTENDANCE)));

        assertEquals(150, updated.studentCount());
        assertTrue(updated.featureOverridesConfigured());
        assertEquals(java.util.Set.of(PlanFeature.STUDENT_MANAGEMENT, PlanFeature.ATTENDANCE),
                updated.enabledFeatures());
    }

    @Test
    void recordsCustomPlanEnquiriesWithNormalizedEmail() {
        when(enquiries.saveAndFlush(any(CustomPlanEnquiry.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.createEnquiry(new CreateEnquiryRequest(
                "  Alex Admin  ", " ADMIN@NORTH.EXAMPLE ", " North School ", 200, " Branch support "));

        assertEquals("Alex Admin", result.contactName());
        assertEquals("admin@north.example", result.email());
        assertEquals("North School", result.institutionName());
        assertEquals("Branch support", result.requirements());
        assertEquals(CustomEnquiryStatus.NEW, result.status());
        verify(enquiries).saveAndFlush(any(CustomPlanEnquiry.class));
    }
}
