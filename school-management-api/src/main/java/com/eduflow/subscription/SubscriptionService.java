package com.eduflow.subscription;

import com.eduflow.school.School;
import com.eduflow.school.SchoolRepository;
import com.eduflow.subscription.SubscriptionDtos.AssignRequest;
import com.eduflow.subscription.SubscriptionDtos.CreateEnquiryRequest;
import com.eduflow.subscription.SubscriptionDtos.EnquiryView;
import com.eduflow.subscription.SubscriptionDtos.EntitlementsRequest;
import com.eduflow.subscription.SubscriptionDtos.FeatureOption;
import com.eduflow.subscription.SubscriptionDtos.PlanView;
import com.eduflow.subscription.SubscriptionDtos.SubscriptionView;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SubscriptionService {
    private final SchoolRepository schools;
    private final SchoolSubscriptionRepository subscriptions;
    private final CustomPlanEnquiryRepository enquiries;

    public SubscriptionService(
            SchoolRepository schools,
            SchoolSubscriptionRepository subscriptions,
            CustomPlanEnquiryRepository enquiries) {
        this.schools = schools;
        this.subscriptions = subscriptions;
        this.enquiries = enquiries;
    }

    @Transactional(readOnly = true)
    public List<PlanView> listPlans() {
        return SubscriptionPlanCatalog.plans().stream()
                .map(plan -> new PlanView(plan.code(), plan.name(), plan.description(),
                        plan.monthlyPricePerStudent(), plan.currency(), plan.minimumStudents(), plan.features(),
                        PlanFeature.all().stream()
                                .map(feature -> featureOption(feature, plan.featureCodes().contains(feature)))
                                .toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubscriptionView> listSubscriptions() {
        return subscriptions.findAllByOrderByUpdatedAtDesc().stream()
                .map(this::toView)
                .toList();
    }

    @Transactional
    public SubscriptionView assignPlan(Long schoolId, AssignRequest request) {
        School school = schools.findById(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("School not found."));
        SchoolSubscription subscription = subscriptions.findBySchool_Id(schoolId)
                .map(existing -> {
                    existing.assign(request.planCode(), request.studentCount());
                    return existing;
                })
                .orElseGet(() -> new SchoolSubscription(school, request.planCode(), request.studentCount()));
        return toView(subscriptions.saveAndFlush(subscription));
    }

    @Transactional
    public SubscriptionView updateStatus(Long schoolId, SubscriptionStatus status) {
        SchoolSubscription subscription = subscriptions.findBySchool_Id(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("Subscription not found."));
        subscription.setStatus(status);
        subscriptions.flush();
        return toView(subscription);
    }

    @Transactional
    public SubscriptionView updateEntitlements(Long schoolId, EntitlementsRequest request) {
        SchoolSubscription subscription = subscriptions.findBySchool_Id(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("Subscription not found."));
        subscription.updateEntitlements(request.studentCount(), request.featureCodes());
        subscriptions.flush();
        return toView(subscription);
    }

    @Transactional
    public EnquiryView createEnquiry(CreateEnquiryRequest request) {
        CustomPlanEnquiry enquiry = new CustomPlanEnquiry(
                request.contactName().trim(),
                request.email().trim().toLowerCase(),
                request.institutionName().trim(),
                request.studentCount(),
                request.requirements() == null ? null : request.requirements().trim());
        return toView(enquiries.saveAndFlush(enquiry));
    }

    @Transactional(readOnly = true)
    public List<EnquiryView> listEnquiries() {
        return enquiries.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toView)
                .toList();
    }

    @Transactional
    public EnquiryView updateEnquiryStatus(Long enquiryId, CustomEnquiryStatus status) {
        CustomPlanEnquiry enquiry = enquiries.findById(enquiryId)
                .orElseThrow(() -> new EntityNotFoundException("Custom plan enquiry not found."));
        enquiry.setStatus(status);
        enquiries.flush();
        return toView(enquiry);
    }

    private SubscriptionView toView(SchoolSubscription subscription) {
        BigDecimal total = subscription.getMonthlyPricePerStudent() == null
                ? null
                : subscription.getMonthlyPricePerStudent()
                        .multiply(BigDecimal.valueOf(subscription.getStudentCount()));
        return new SubscriptionView(
                subscription.getId(),
                subscription.getSchool().getId(),
                subscription.getSchool().getName(),
                subscription.getSchool().getCode(),
                subscription.getPlanCode(),
                subscription.getStudentCount(),
                subscription.getMonthlyPricePerStudent(),
                total,
                "INR",
                subscription.getStatus(),
                subscription.isFeatureOverridesConfigured(),
                subscription.enabledFeatures(),
                subscription.getCreatedAt(),
                subscription.getUpdatedAt());
    }

    private static FeatureOption featureOption(PlanFeature feature, boolean includedByDefault) {
        return new FeatureOption(feature, feature.label(), feature.description(),
                includedByDefault, feature.availableInApp());
    }

    private EnquiryView toView(CustomPlanEnquiry enquiry) {
        return new EnquiryView(
                enquiry.getId(),
                enquiry.getContactName(),
                enquiry.getEmail(),
                enquiry.getInstitutionName(),
                enquiry.getStudentCount(),
                enquiry.getRequirements(),
                enquiry.getStatus(),
                enquiry.getCreatedAt(),
                enquiry.getUpdatedAt());
    }
}
