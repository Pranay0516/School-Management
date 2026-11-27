package com.eduflow.menu;

import com.eduflow.subscription.PlanFeature;

import java.util.List;
import java.util.Set;

public final class MenuCatalog {
    private static final Set<String> ALL_ROLES = Set.of("ADMIN", "TEACHER", "STUDENT", "PARENT");

    public static final List<Definition> ITEMS = List.of(
            new Definition("Dashboard", "/", "dashboard", "Operations", ALL_ROLES, null),
            new Definition("Students", "/students", "students", "Students", Set.of("ADMIN", "TEACHER"),
                    PlanFeature.STUDENT_MANAGEMENT),
            new Definition("Teachers", "/teachers", "teachers", "Staff", Set.of("ADMIN"),
                    PlanFeature.STAFF_MANAGEMENT),
            new Definition("Departments", "/departments", "departments", "Staff", Set.of("ADMIN"),
                    PlanFeature.STAFF_MANAGEMENT),
            new Definition("Members", "/members", "students", "Staff", Set.of("ADMIN"),
                    PlanFeature.STAFF_MANAGEMENT),
            new Definition("Attendance", "/attendance", "attendance", "Academics", ALL_ROLES,
                    PlanFeature.ATTENDANCE),
            new Definition("Examinations", "/examinations", "exams", "Academics", ALL_ROLES,
                    PlanFeature.EXAM_MANAGEMENT),
            new Definition("Question Papers", "/question-papers", "papers", "Academics",
                    Set.of("ADMIN", "TEACHER"), PlanFeature.EXAM_MANAGEMENT),
            new Definition("Home", "/home", "dashboard", "Workspace",
                    Set.of("TEACHER", "STUDENT", "PARENT"), null),
            new Definition("My Classes", "/my-classes", "students", "Workspace", Set.of("TEACHER"),
                    PlanFeature.STAFF_MANAGEMENT),
            new Definition("Exam Papers", "/exam-papers", "papers", "Workspace", Set.of("TEACHER"),
                    PlanFeature.EXAM_MANAGEMENT),
            new Definition("Timetable", "/timetable", "timetable", "Workspace",
                    Set.of("TEACHER", "STUDENT", "PARENT"), PlanFeature.TIMETABLE_MANAGEMENT),
            new Definition("Leave", "/leave", "leaves", "Workspace", Set.of("TEACHER"),
                    PlanFeature.STAFF_MANAGEMENT),
            new Definition("Results", "/results", "results", "Workspace", Set.of("STUDENT", "PARENT"),
                    PlanFeature.EXAM_MANAGEMENT),
            new Definition("Notices", "/notices", "notices", "Workspace", Set.of("STUDENT", "PARENT"),
                    PlanFeature.IN_APP_NOTIFICATIONS),
            new Definition("Fees", "/fees", "fees", "Finance", Set.of("ADMIN", "STUDENT", "PARENT"),
                    PlanFeature.FEE_MANAGEMENT),
            new Definition("Leave Approvals", "/leave-approvals", "leaves", "Staff", Set.of("ADMIN"),
                    PlanFeature.STAFF_MANAGEMENT),
            new Definition("Menu Management", "/menu-management", "settings", "Admin", Set.of("ADMIN"), null),
            new Definition("School Branding", "/school-branding", "settings", "Admin", Set.of("ADMIN"), null));

    private MenuCatalog() {}

    public record Definition(
            String title, String route, String icon, String category, Set<String> allowedRoles,
            PlanFeature feature) {}
}
