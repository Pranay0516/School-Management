package com.eduflow.subscription;

import com.eduflow.school.School;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionEntitlementServiceTest {
    @Mock
    private SchoolSubscriptionRepository subscriptions;

    @Test
    void appliesStudentLimitsOnlyToActiveSubscriptions() {
        SubscriptionEntitlementService entitlements = new SubscriptionEntitlementService(subscriptions);
        School school = new School("North School", "NORTH1", "Pune");
        SchoolSubscription active = new SchoolSubscription(school, PlanCode.BASIC, 100);
        active.setStatus(SubscriptionStatus.ACTIVE);
        when(subscriptions.findBySchoolIdForUpdate(1L)).thenReturn(Optional.of(active));

        assertThrows(IllegalArgumentException.class, () -> entitlements.assertStudentCapacity(1L, () -> 100));
        entitlements.assertStudentCapacity(1L, () -> 99);

        active.setStatus(SubscriptionStatus.PENDING);
        entitlements.assertStudentCapacity(1L, () -> 100);
    }

    @Test
    void honorsSchoolFeatureOverridesAndLeavesUnsubscribedSchoolsUnrestricted() {
        SubscriptionEntitlementService entitlements = new SubscriptionEntitlementService(subscriptions);
        SchoolSubscription active = new SchoolSubscription(
                new School("North School", "NORTH1", "Pune"), PlanCode.STANDARD, 100);
        active.setStatus(SubscriptionStatus.ACTIVE);
        active.updateEntitlements(100, Set.of(PlanFeature.STUDENT_MANAGEMENT));
        when(subscriptions.findBySchool_Id(1L)).thenReturn(Optional.of(active));
        when(subscriptions.findBySchool_Id(2L)).thenReturn(Optional.empty());

        assertFalse(entitlements.isFeatureEnabled(1L, PlanFeature.SMS_NOTIFICATIONS));
        assertTrue(entitlements.isFeatureEnabled(2L, PlanFeature.SMS_NOTIFICATIONS));
    }
}
