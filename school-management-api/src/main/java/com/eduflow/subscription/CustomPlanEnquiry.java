package com.eduflow.subscription;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "custom_plan_enquiries")
public class CustomPlanEnquiry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "contact_name", nullable = false, length = 120)
    private String contactName;

    @Column(nullable = false, length = 191)
    private String email;

    @Column(name = "institution_name", nullable = false, length = 150)
    private String institutionName;

    @Column(name = "student_count", nullable = false)
    private int studentCount;

    @Column(length = 2000)
    private String requirements;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CustomEnquiryStatus status = CustomEnquiryStatus.NEW;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomPlanEnquiry() {}

    public CustomPlanEnquiry(
            String contactName, String email, String institutionName, int studentCount, String requirements) {
        this.contactName = contactName;
        this.email = email;
        this.institutionName = institutionName;
        this.studentCount = studentCount;
        this.requirements = requirements;
    }

    public void setStatus(CustomEnquiryStatus status) {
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
    public String getContactName() { return contactName; }
    public String getEmail() { return email; }
    public String getInstitutionName() { return institutionName; }
    public int getStudentCount() { return studentCount; }
    public String getRequirements() { return requirements; }
    public CustomEnquiryStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
