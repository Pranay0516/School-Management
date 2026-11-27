package com.eduflow.subscription;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class SubscriptionDtos {
    private SubscriptionDtos() {}

    public record PlanView(
            PlanCode code,
            String name,
            String description,
            BigDecimal monthlyPricePerStudent,
            String currency,
            int minimumStudents,
            List<String> features) {}

    public record AssignRequest(
            @NotNull PlanCode planCode,
            @Min(100) @Max(1_000_000) int studentCount) {}

    public record StatusRequest(@NotNull SubscriptionStatus status) {}

    public record SubscriptionView(
            Long id,
            Long schoolId,
            String schoolName,
            String schoolCode,
            PlanCode planCode,
            int studentCount,
            BigDecimal monthlyPricePerStudent,
            BigDecimal estimatedMonthlyTotal,
            String currency,
            SubscriptionStatus status,
            Instant createdAt,
            Instant updatedAt) {}

    public record CreateEnquiryRequest(
            @NotBlank @Size(max = 120) String contactName,
            @NotBlank @Email @Size(max = 191) String email,
            @NotBlank @Size(max = 150) String institutionName,
            @Min(100) @Max(1_000_000) int studentCount,
            @Size(max = 2000) String requirements) {}

    public record EnquiryStatusRequest(@NotNull CustomEnquiryStatus status) {}

    public record EnquiryView(
            Long id,
            String contactName,
            String email,
            String institutionName,
            int studentCount,
            String requirements,
            CustomEnquiryStatus status,
            Instant createdAt,
            Instant updatedAt) {}
}
