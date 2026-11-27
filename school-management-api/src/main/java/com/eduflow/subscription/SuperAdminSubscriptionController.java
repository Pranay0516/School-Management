package com.eduflow.subscription;

import com.eduflow.subscription.SubscriptionDtos.AssignRequest;
import com.eduflow.subscription.SubscriptionDtos.CreateEnquiryRequest;
import com.eduflow.subscription.SubscriptionDtos.EnquiryStatusRequest;
import com.eduflow.subscription.SubscriptionDtos.EnquiryView;
import com.eduflow.subscription.SubscriptionDtos.EntitlementsRequest;
import com.eduflow.subscription.SubscriptionDtos.PlanView;
import com.eduflow.subscription.SubscriptionDtos.StatusRequest;
import com.eduflow.subscription.SubscriptionDtos.SubscriptionView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/super-admin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminSubscriptionController {
    private final SubscriptionService subscriptions;

    public SuperAdminSubscriptionController(SubscriptionService subscriptions) {
        this.subscriptions = subscriptions;
    }

    @GetMapping("/subscription-plans")
    public List<PlanView> listPlans() {
        return subscriptions.listPlans();
    }

    @GetMapping("/subscriptions")
    public List<SubscriptionView> listSubscriptions() {
        return subscriptions.listSubscriptions();
    }

    @PutMapping("/schools/{schoolId}/subscription")
    public SubscriptionView assignPlan(
            @PathVariable Long schoolId,
            @Valid @RequestBody AssignRequest request) {
        return subscriptions.assignPlan(schoolId, request);
    }

    @PatchMapping("/schools/{schoolId}/subscription/status")
    public SubscriptionView updateSubscriptionStatus(
            @PathVariable Long schoolId,
            @Valid @RequestBody StatusRequest request) {
        return subscriptions.updateStatus(schoolId, request.status());
    }

    @PutMapping("/schools/{schoolId}/subscription/entitlements")
    public SubscriptionView updateEntitlements(
            @PathVariable Long schoolId,
            @Valid @RequestBody EntitlementsRequest request) {
        return subscriptions.updateEntitlements(schoolId, request);
    }

    @GetMapping("/custom-plan-enquiries")
    public List<EnquiryView> listEnquiries() {
        return subscriptions.listEnquiries();
    }

    @PostMapping("/custom-plan-enquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public EnquiryView createEnquiry(@Valid @RequestBody CreateEnquiryRequest request) {
        return subscriptions.createEnquiry(request);
    }

    @PatchMapping("/custom-plan-enquiries/{enquiryId}/status")
    public EnquiryView updateEnquiryStatus(
            @PathVariable Long enquiryId,
            @Valid @RequestBody EnquiryStatusRequest request) {
        return subscriptions.updateEnquiryStatus(enquiryId, request.status());
    }
}
