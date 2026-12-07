package com.eduflow.school;

import com.eduflow.auth.UserAccount;
import com.eduflow.auth.UserAccountRepository;
import com.eduflow.student.StudentRepository;
import com.eduflow.subscription.PlanCode;
import com.eduflow.subscription.SchoolSubscription;
import com.eduflow.subscription.SchoolSubscriptionRepository;
import com.eduflow.subscription.SubscriptionStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SuperAdminDashboardService {
    private final SchoolRepository schools;
    private final StudentRepository students;
    private final UserAccountRepository accounts;
    private final SchoolSubscriptionRepository subscriptions;

    public SuperAdminDashboardService(
            SchoolRepository schools,
            StudentRepository students,
            UserAccountRepository accounts,
            SchoolSubscriptionRepository subscriptions) {
        this.schools = schools;
        this.students = students;
        this.accounts = accounts;
        this.subscriptions = subscriptions;
    }

    @Transactional(readOnly = true)
    public DashboardOverview overview() {
        List<School> allSchools = new ArrayList<>(schools.findAll());
        List<SchoolSubscription> allSubscriptions = subscriptions.findAllByOrderByUpdatedAtDesc();
        Map<Long, Long> studentsBySchool = new HashMap<>();
        long totalStudents = 0;
        for (StudentRepository.SchoolStudentCount row : students.countStudentsBySchool()) {
            long count = row.getStudentCount();
            studentsBySchool.put(row.getSchoolId(), count);
            totalStudents += count;
        }

        Map<Long, Map<UserAccount.Role, Long>> accountsBySchool = new HashMap<>();
        Map<UserAccount.Role, Long> accountTotals = new EnumMap<>(UserAccount.Role.class);
        long totalUsers = 0;
        for (UserAccountRepository.SchoolRoleCount row : accounts.countAccountsBySchoolAndRole()) {
            accountsBySchool.computeIfAbsent(row.getSchoolId(), ignored -> new EnumMap<>(UserAccount.Role.class))
                    .put(row.getRole(), row.getAccountCount());
            Long previous = accountTotals.get(row.getRole());
            accountTotals.put(row.getRole(), (previous == null ? 0 : previous) + row.getAccountCount());
            totalUsers += row.getAccountCount();
        }

        Map<PlanCode, Long> planCounts = new EnumMap<>(PlanCode.class);
        Map<Long, SchoolSubscription> subscriptionsBySchool = new HashMap<>();
        for (PlanCode code : PlanCode.values()) {
            planCounts.put(code, 0L);
        }

        long activeSubscriptions = 0;
        long pendingSubscriptionsCount = 0;
        long cancelledSubscriptions = 0;
        BigDecimal activeMonthlyEstimate = BigDecimal.ZERO;
        BigDecimal pendingDueEstimate = BigDecimal.ZERO;
        boolean activePriceUnavailable = false;
        boolean pendingPriceUnavailable = false;
        List<PendingSubscription> pendingSchools = new ArrayList<>();

        for (SchoolSubscription subscription : allSubscriptions) {
            subscriptionsBySchool.put(subscription.getSchool().getId(), subscription);
            planCounts.compute(subscription.getPlanCode(), (ignored, count) -> count + 1);
            BigDecimal estimate = monthlyEstimate(subscription);

            if (subscription.getStatus() == SubscriptionStatus.ACTIVE) {
                activeSubscriptions++;
                if (estimate == null) {
                    activePriceUnavailable = true;
                } else {
                    activeMonthlyEstimate = activeMonthlyEstimate.add(estimate);
                }
            } else if (subscription.getStatus() == SubscriptionStatus.PENDING) {
                pendingSubscriptionsCount++;
                if (estimate == null) {
                    pendingPriceUnavailable = true;
                } else {
                    pendingDueEstimate = pendingDueEstimate.add(estimate);
                }
                pendingSchools.add(new PendingSubscription(
                        subscription.getSchool().getName(),
                        subscription.getSchool().getCode(),
                        subscription.getPlanCode(),
                        subscription.getStudentCount(),
                        estimate));
            } else if (subscription.getStatus() == SubscriptionStatus.CANCELLED) {
                cancelledSubscriptions++;
            }
        }

        List<PlanCount> planDistribution = planCounts.entrySet().stream()
                .map(entry -> new PlanCount(entry.getKey(), entry.getValue()))
                .toList();
        allSchools.sort((left, right) -> left.getName().compareToIgnoreCase(right.getName()));
        List<SchoolDashboardRow> schoolRows = new ArrayList<>();
        long activeSchools = 0;
        for (School school : allSchools) {
            if (school.isActive()) activeSchools++;
            Map<UserAccount.Role, Long> schoolAccounts =
                    accountsBySchool.getOrDefault(school.getId(), Map.of());
            long schoolUserCount = 0;
            for (Long count : schoolAccounts.values()) {
                if (count != null) schoolUserCount += count;
            }
            SchoolSubscription subscription = subscriptionsBySchool.get(school.getId());
            BigDecimal estimate = subscription == null ? null : monthlyEstimate(subscription);
            BigDecimal dueEstimate = subscription != null
                    && subscription.getStatus() == SubscriptionStatus.PENDING ? estimate : null;
            schoolRows.add(new SchoolDashboardRow(
                    school.getId(),
                    school.getName(),
                    school.getCode(),
                    school.getCity(),
                    school.isActive(),
                    studentsBySchool.getOrDefault(school.getId(), 0L),
                    schoolUserCount,
                    schoolAccounts.getOrDefault(UserAccount.Role.ADMIN, 0L),
                    schoolAccounts.getOrDefault(UserAccount.Role.TEACHER, 0L),
                    schoolAccounts.getOrDefault(UserAccount.Role.STUDENT, 0L),
                    subscription == null ? null : subscription.getPlanCode(),
                    subscription == null ? null : subscription.getStatus(),
                    subscription == null ? null : subscription.getStudentCount(),
                    estimate,
                    dueEstimate));
        }

        return new DashboardOverview(
                allSchools.size(),
                activeSchools,
                allSchools.size() - activeSchools,
                totalStudents,
                totalUsers,
                accountTotals.getOrDefault(UserAccount.Role.ADMIN, 0L),
                accountTotals.getOrDefault(UserAccount.Role.TEACHER, 0L),
                accountTotals.getOrDefault(UserAccount.Role.STUDENT, 0L),
                activeSubscriptions,
                pendingSubscriptionsCount,
                cancelledSubscriptions,
                activePriceUnavailable ? null : activeMonthlyEstimate,
                pendingPriceUnavailable ? null : pendingDueEstimate,
                "INR",
                planDistribution,
                pendingSchools,
                schoolRows);
    }

    private static BigDecimal monthlyEstimate(SchoolSubscription subscription) {
        BigDecimal price = subscription.getMonthlyPricePerStudent();
        return price == null ? null : price.multiply(BigDecimal.valueOf(subscription.getStudentCount()));
    }

    public record DashboardOverview(
            long totalSchools,
            long activeSchools,
            long inactiveSchools,
            long totalStudents,
            long totalUsers,
            long adminAccountCount,
            long teacherAccountCount,
            long studentAccountCount,
            long activeSubscriptionCount,
            long pendingSubscriptionCount,
            long cancelledSubscriptionCount,
            BigDecimal activeMonthlyEstimate,
            BigDecimal pendingDueEstimate,
            String currency,
            List<PlanCount> planDistribution,
            List<PendingSubscription> pendingSubscriptions,
            List<SchoolDashboardRow> schools) {}

    public record PlanCount(PlanCode planCode, long subscriptionCount) {}

    public record PendingSubscription(
            String schoolName,
            String schoolCode,
            PlanCode planCode,
            int studentCount,
            BigDecimal estimatedMonthlyTotal) {}

    public record SchoolDashboardRow(
            Long schoolId,
            String schoolName,
            String schoolCode,
            String city,
            boolean active,
            long studentCount,
            long userCount,
            long adminAccountCount,
            long teacherAccountCount,
            long studentAccountCount,
            PlanCode planCode,
            SubscriptionStatus subscriptionStatus,
            Integer planStudentLimit,
            BigDecimal monthlyTotal,
            BigDecimal amountDueEstimate) {}
}
