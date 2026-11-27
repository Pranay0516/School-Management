package com.eduflow.subscription;

import com.eduflow.school.School;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "school_subscriptions", uniqueConstraints = {
        @UniqueConstraint(name = "uk_school_subscription_school", columnNames = "school_id")
})
public class SchoolSubscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan_code", nullable = false, length = 16)
    private PlanCode planCode;

    @Column(name = "student_count", nullable = false)
    private int studentCount;

    @Column(name = "monthly_price_per_student", precision = 10, scale = 2)
    private BigDecimal monthlyPricePerStudent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SubscriptionStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SchoolSubscription() {}

    public SchoolSubscription(School school, PlanCode planCode, int studentCount) {
        this.school = school;
        assign(planCode, studentCount);
        this.status = SubscriptionStatus.PENDING;
    }

    public void assign(PlanCode planCode, int studentCount) {
        SubscriptionPlanCatalog.Plan plan = SubscriptionPlanCatalog.require(planCode);
        if (studentCount < plan.minimumStudents()
                || studentCount > SubscriptionPlanCatalog.MAXIMUM_STUDENTS) {
            throw new IllegalArgumentException(
                    "Student count must be between " + plan.minimumStudents() + " and "
                            + SubscriptionPlanCatalog.MAXIMUM_STUDENTS + ".");
        }
        this.planCode = planCode;
        this.studentCount = studentCount;
        this.monthlyPricePerStudent = plan.monthlyPricePerStudent();
        this.status = SubscriptionStatus.PENDING;
    }

    public void setStatus(SubscriptionStatus status) {
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public PlanCode getPlanCode() { return planCode; }
    public int getStudentCount() { return studentCount; }
    public BigDecimal getMonthlyPricePerStudent() { return monthlyPricePerStudent; }
    public SubscriptionStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
