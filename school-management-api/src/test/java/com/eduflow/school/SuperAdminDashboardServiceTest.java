package com.eduflow.school;

import com.eduflow.auth.UserAccount;
import com.eduflow.auth.UserAccountRepository;
import com.eduflow.student.StudentRepository;
import com.eduflow.subscription.PlanCode;
import com.eduflow.subscription.SchoolSubscription;
import com.eduflow.subscription.SchoolSubscriptionRepository;
import com.eduflow.subscription.SubscriptionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SuperAdminDashboardServiceTest {
    @Mock
    private SchoolRepository schools;
    @Mock
    private StudentRepository students;
    @Mock
    private UserAccountRepository accounts;
    @Mock
    private SchoolSubscriptionRepository subscriptions;

    private SuperAdminDashboardService service;

    @BeforeEach
    void setUp() {
        service = new SuperAdminDashboardService(schools, students, accounts, subscriptions);
    }

    @Test
    void aggregatesPlatformAccountsStudentsAndSubscriptionEstimates() {
        School riverdale = school(1L, "Riverdale School", "RD01", true);
        School north = school(2L, "North School", "NS01", true);
        School south = school(3L, "South School", "SS01", false);
        when(schools.findAll()).thenReturn(List.of(riverdale, north, south));
        var studentCounts = List.of(studentCount(1L, 100), studentCount(2L, 20));
        var accountCounts = List.of(
                accountCount(1L, UserAccount.Role.ADMIN, 1),
                accountCount(1L, UserAccount.Role.TEACHER, 1),
                accountCount(1L, UserAccount.Role.STUDENT, 100),
                accountCount(2L, UserAccount.Role.ADMIN, 1),
                accountCount(2L, UserAccount.Role.TEACHER, 1),
                accountCount(2L, UserAccount.Role.STUDENT, 20),
                accountCount(3L, UserAccount.Role.ADMIN, 1),
                accountCount(3L, UserAccount.Role.TEACHER, 1));
        when(students.countStudentsBySchool()).thenReturn(studentCounts);
        when(accounts.countAccountsBySchoolAndRole()).thenReturn(accountCounts);

        SchoolSubscription active = new SchoolSubscription(riverdale, PlanCode.BASIC, 100);
        active.setStatus(SubscriptionStatus.ACTIVE);
        SchoolSubscription pending = new SchoolSubscription(north, PlanCode.STANDARD, 100);
        SchoolSubscription cancelled = new SchoolSubscription(south, PlanCode.PREMIUM, 100);
        cancelled.setStatus(SubscriptionStatus.CANCELLED);
        when(subscriptions.findAllByOrderByUpdatedAtDesc()).thenReturn(List.of(active, pending, cancelled));

        var overview = service.overview();

        assertEquals(3L, overview.totalSchools());
        assertEquals(2L, overview.activeSchools());
        assertEquals(1L, overview.inactiveSchools());
        assertEquals(120L, overview.totalStudents());
        assertEquals(126L, overview.totalUsers());
        assertEquals(3L, overview.adminAccountCount());
        assertEquals(1L, overview.activeSubscriptionCount());
        assertEquals(1L, overview.pendingSubscriptionCount());
        assertEquals(1L, overview.cancelledSubscriptionCount());
        assertEquals(new BigDecimal("5000.00"), overview.activeMonthlyEstimate());
        assertEquals(new BigDecimal("10000.00"), overview.pendingDueEstimate());
        assertEquals(1L, overview.planDistribution().stream()
                .filter(plan -> plan.planCode() == PlanCode.STANDARD)
                .findFirst().orElseThrow().subscriptionCount());
        assertEquals("North School", overview.pendingSubscriptions().getFirst().schoolName());
        assertEquals(new BigDecimal("10000.00"),
                overview.pendingSubscriptions().getFirst().estimatedMonthlyTotal());
        var northDetails = overview.schools().stream()
                .filter(school -> school.schoolCode().equals("NS01"))
                .findFirst().orElseThrow();
        assertEquals(20L, northDetails.studentCount());
        assertEquals(22L, northDetails.userCount());
        assertEquals(1L, northDetails.adminAccountCount());
        assertEquals(PlanCode.STANDARD, northDetails.planCode());
        assertEquals(new BigDecimal("10000.00"), northDetails.amountDueEstimate());
    }

    @Test
    void marksEstimatesUnavailableWhenCustomPlanPricingIsNotConfigured() {
        SchoolSubscription custom = new SchoolSubscription(
                new School("Custom School", "CS01", "Pune"), PlanCode.CUSTOM, 100);
        custom.setStatus(SubscriptionStatus.ACTIVE);
        when(subscriptions.findAllByOrderByUpdatedAtDesc()).thenReturn(List.of(custom));

        var overview = service.overview();

        assertNull(overview.activeMonthlyEstimate());
        assertEquals(BigDecimal.ZERO, overview.pendingDueEstimate());
    }

    private static School school(long id, String name, String code, boolean active) {
        School school = mock(School.class);
        when(school.getId()).thenReturn(id);
        when(school.getName()).thenReturn(name);
        when(school.getCode()).thenReturn(code);
        when(school.getCity()).thenReturn("Pune");
        when(school.isActive()).thenReturn(active);
        return school;
    }

    private static StudentRepository.SchoolStudentCount studentCount(long schoolId, long count) {
        StudentRepository.SchoolStudentCount row = mock(StudentRepository.SchoolStudentCount.class);
        when(row.getSchoolId()).thenReturn(schoolId);
        when(row.getStudentCount()).thenReturn(count);
        return row;
    }

    private static UserAccountRepository.SchoolRoleCount accountCount(
            long schoolId, UserAccount.Role role, long count) {
        UserAccountRepository.SchoolRoleCount row = mock(UserAccountRepository.SchoolRoleCount.class);
        when(row.getSchoolId()).thenReturn(schoolId);
        when(row.getRole()).thenReturn(role);
        when(row.getAccountCount()).thenReturn(count);
        return row;
    }
}
