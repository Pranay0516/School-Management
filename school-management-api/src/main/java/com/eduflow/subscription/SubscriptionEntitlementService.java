package com.eduflow.subscription;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;

import java.util.Set;
import java.util.function.LongSupplier;

@Service
public class SubscriptionEntitlementService {
    private final SchoolSubscriptionRepository subscriptions;

    public SubscriptionEntitlementService(SchoolSubscriptionRepository subscriptions) {
        this.subscriptions = subscriptions;
    }

    @Transactional(readOnly = true)
    public boolean isFeatureEnabled(Long schoolId, PlanFeature feature) {
        return subscriptions.findBySchool_Id(schoolId)
                .filter(subscription -> subscription.getStatus() == SubscriptionStatus.ACTIVE)
                .map(subscription -> subscription.enabledFeatures().contains(feature))
                .orElse(true);
    }

    @Transactional(readOnly = true)
    public void assertFeatureEnabled(Long schoolId, PlanFeature feature) {
        if (!isFeatureEnabled(schoolId, feature)) {
            throw new AccessDeniedException(feature.label()
                    + " is not included in this school's active plan.");
        }
    }

    @Transactional(readOnly = true)
    public Set<PlanFeature> enabledFeatures(Long schoolId) {
        return subscriptions.findBySchool_Id(schoolId)
                .filter(subscription -> subscription.getStatus() == SubscriptionStatus.ACTIVE)
                .map(SchoolSubscription::enabledFeatures)
                .orElse(Set.copyOf(PlanFeature.all()));
    }

    @Transactional
    public void assertStudentCapacity(Long schoolId, LongSupplier activeStudentCount) {
        subscriptions.findBySchoolIdForUpdate(schoolId)
                .filter(subscription -> subscription.getStatus() == SubscriptionStatus.ACTIVE)
                .ifPresent(subscription -> {
                    if (activeStudentCount.getAsLong() >= subscription.getStudentCount()) {
                        throw new IllegalArgumentException(
                                "The active student limit of " + subscription.getStudentCount()
                                        + " has been reached. Increase the school's student limit to continue.");
                    }
                });
    }
}
