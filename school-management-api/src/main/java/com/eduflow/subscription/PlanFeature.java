package com.eduflow.subscription;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public enum PlanFeature {
    STUDENT_MANAGEMENT("Student management", "Student records, accounts, and enrollment capacity.", true),
    STAFF_MANAGEMENT("Staff management", "Teacher records, staff accounts, and departments.", true),
    ATTENDANCE("Attendance", "Record and review student attendance.", true),
    BASIC_REPORTS("Basic reports", "Core school activity and attendance summaries.", true),
    EMAIL_SUPPORT("Email support", "Contact platform support by email.", false),
    STUDENT_APP_ACCESS("Student mobile app access", "Provide student access from mobile devices.", false),
    STANDARD_ROLE_ACCESS("Standard role-based access", "Use the built-in school account roles.", true),
    IN_APP_NOTIFICATIONS("In-app notifications", "Notices and in-app updates.", true),
    TRANSPORT_MANAGEMENT("Transport management", "School transport routes and vehicle operations.", false),
    FEE_MANAGEMENT("Fee management", "Fee records, balances, and payment tracking.", true),
    HOMEWORK_MANAGEMENT("Homework management", "Publish homework and track student submissions.", false),
    EXAM_MANAGEMENT("Exams and report cards", "Examinations, exam papers, and student results.", true),
    SMS_NOTIFICATIONS("SMS notifications", "Send school notifications through an SMS provider.", false),
    STAFF_APP_ACCESS("Staff mobile app access", "Provide staff access from mobile devices.", false),
    TIMETABLE_MANAGEMENT("Timetable management", "Publish staff and student timetables.", true),
    AI_ASSESSMENTS("AI assessments", "AI-supported mock tests and assessment tools.", false),
    ONLINE_COURSES("Online courses", "Online courses and learning resources.", false),
    WHATSAPP_NOTIFICATIONS("WhatsApp notifications", "Send school notifications through WhatsApp.", false),
    FEEDBACK_FORMS("Feedback and insights", "Collect feedback and review school insights.", false),
    CUSTOM_ROLES("Custom roles", "Configure role-specific access beyond standard roles.", false),
    MULTI_BRANCH("Multi-branch management", "Manage multiple campuses under one organization.", false),
    CUSTOM_INTEGRATIONS("Custom integrations", "Connect external LMS, ERP, and school systems.", false),
    DATA_EXPORTS("Data exports", "Export school records and reports.", false),
    DEDICATED_ACCOUNT_MANAGER("Dedicated account manager", "Receive a dedicated account contact.", false),
    PRIORITY_SUPPORT("Priority support", "Receive dedicated priority support.", false);

    private final String label;
    private final String description;
    private final boolean availableInApp;

    PlanFeature(String label, String description, boolean availableInApp) {
        this.label = label;
        this.description = description;
        this.availableInApp = availableInApp;
    }

    public String label() { return label; }
    public String description() { return description; }
    public boolean availableInApp() { return availableInApp; }

    public static List<PlanFeature> all() {
        return List.of(values());
    }

    public static Set<PlanFeature> includedByDefault(PlanCode planCode) {
        EnumSet<PlanFeature> features = EnumSet.of(
                STUDENT_MANAGEMENT, STAFF_MANAGEMENT, ATTENDANCE, BASIC_REPORTS,
                EMAIL_SUPPORT, STUDENT_APP_ACCESS, STANDARD_ROLE_ACCESS, IN_APP_NOTIFICATIONS);
        if (planCode != PlanCode.BASIC) {
            features.addAll(EnumSet.of(TRANSPORT_MANAGEMENT, FEE_MANAGEMENT,
                    HOMEWORK_MANAGEMENT, EXAM_MANAGEMENT, SMS_NOTIFICATIONS, STAFF_APP_ACCESS));
        }
        if (planCode == PlanCode.PREMIUM || planCode == PlanCode.CUSTOM) {
            features.addAll(EnumSet.of(TIMETABLE_MANAGEMENT, AI_ASSESSMENTS,
                    ONLINE_COURSES, WHATSAPP_NOTIFICATIONS, FEEDBACK_FORMS, CUSTOM_ROLES));
        }
        if (planCode == PlanCode.CUSTOM) {
            features.addAll(EnumSet.of(MULTI_BRANCH, CUSTOM_INTEGRATIONS, DATA_EXPORTS,
                    DEDICATED_ACCOUNT_MANAGER, PRIORITY_SUPPORT));
        }
        return Set.copyOf(features);
    }
}
