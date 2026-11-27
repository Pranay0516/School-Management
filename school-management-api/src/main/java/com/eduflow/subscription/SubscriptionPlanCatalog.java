package com.eduflow.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public final class SubscriptionPlanCatalog {
    public static final int MINIMUM_STUDENTS = 100;
    public static final int MAXIMUM_STUDENTS = 1_000_000;

    private SubscriptionPlanCatalog() {}

    public record Plan(
            PlanCode code,
            String name,
            String description,
            BigDecimal monthlyPricePerStudent,
            String currency,
            int minimumStudents,
            List<String> features,
            Set<PlanFeature> featureCodes) {}

    public static List<Plan> plans() {
        return List.of(
                new Plan(PlanCode.BASIC, "Basic",
                        "A budget-friendly start for digitizing essential school operations.",
                        new BigDecimal("50.00"), "INR", MINIMUM_STUDENTS,
                        List.of("Student & Staff Management", "Attendance Management", "Basic Reports",
                                "Email Support", "Student Mobile App Access",
                                "Standard Role-Based Access Control", "In-app Notification"),
                        PlanFeature.includedByDefault(PlanCode.BASIC)),
                new Plan(PlanCode.STANDARD, "Standard",
                        "More control to manage academics and school communication efficiently.",
                        new BigDecimal("100.00"), "INR", MINIMUM_STUDENTS,
                        List.of("Everything in Basic", "Transport Management", "Fee & Payment Management",
                                "Homework & Exam Management", "Gradebook & Report Cards",
                                "SMS Notifications", "Staff Mobile Application"),
                        PlanFeature.includedByDefault(PlanCode.STANDARD)),
                new Plan(PlanCode.PREMIUM, "Premium",
                        "A complete suite of tools for well-established institutions.",
                        new BigDecimal("150.00"), "INR", MINIMUM_STUDENTS,
                        List.of("Everything in Standard", "AI Mock Test", "Timetable Management",
                                "Online Course and Training", "WhatsApp Notifications",
                                "Feedback & Insights Form", "Custom Role-Based Access Control"),
                        PlanFeature.includedByDefault(PlanCode.PREMIUM)),
                new Plan(PlanCode.CUSTOM, "Custom",
                        "Tailored solutions for institutions that need custom integrations and support.",
                        null, "INR", MINIMUM_STUDENTS,
                        List.of("Everything in Premium", "Custom Integrations (LMS, ERP, etc.)",
                                "Multi-Institution/Branch Management", "Dedicated Account Manager",
                                "24/7 Priority Support"),
                        PlanFeature.includedByDefault(PlanCode.CUSTOM)));
    }

    public static Plan require(PlanCode code) {
        return plans().stream()
                .filter(plan -> plan.code() == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown subscription plan."));
    }
}
