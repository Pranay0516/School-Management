package com.eduflow.menu;

import java.util.List;
import java.util.Set;

public final class MenuCatalog {
    private static final Set<String> ALL_ROLES = Set.of("ADMIN", "TEACHER", "STUDENT", "PARENT");

    public static final List<Definition> ITEMS = List.of(
            new Definition("Dashboard", "/", "dashboard", "Operations", ALL_ROLES),
            new Definition("Students", "/students", "students", "Students", Set.of("ADMIN", "TEACHER")),
            new Definition("Teachers", "/teachers", "teachers", "Staff", Set.of("ADMIN")),
            new Definition("Departments", "/departments", "departments", "Staff", Set.of("ADMIN")),
            new Definition("Members", "/members", "students", "Staff", Set.of("ADMIN")),
            new Definition("Attendance", "/attendance", "attendance", "Academics", ALL_ROLES),
            new Definition("Examinations", "/examinations", "exams", "Academics", ALL_ROLES),
            new Definition("Question Papers", "/question-papers", "papers", "Academics",
                    Set.of("ADMIN", "TEACHER")),
            new Definition("Home", "/home", "dashboard", "Workspace",
                    Set.of("TEACHER", "STUDENT", "PARENT")),
            new Definition("My Classes", "/my-classes", "students", "Workspace", Set.of("TEACHER")),
            new Definition("Exam Papers", "/exam-papers", "papers", "Workspace", Set.of("TEACHER")),
            new Definition("Timetable", "/timetable", "timetable", "Workspace",
                    Set.of("TEACHER", "STUDENT", "PARENT")),
            new Definition("Leave", "/leave", "leaves", "Workspace", Set.of("TEACHER")),
            new Definition("Results", "/results", "results", "Workspace", Set.of("STUDENT", "PARENT")),
            new Definition("Notices", "/notices", "notices", "Workspace", Set.of("STUDENT", "PARENT")),
            new Definition("Fees", "/fees", "fees", "Finance", Set.of("ADMIN", "STUDENT", "PARENT")),
            new Definition("Leave Approvals", "/leave-approvals", "leaves", "Staff", Set.of("ADMIN")),
            new Definition("Menu Management", "/menu-management", "settings", "Admin", Set.of("ADMIN")),
            new Definition("School Branding", "/school-branding", "settings", "Admin", Set.of("ADMIN")));

    private MenuCatalog() {}

    public record Definition(
            String title, String route, String icon, String category, Set<String> allowedRoles) {}
}
