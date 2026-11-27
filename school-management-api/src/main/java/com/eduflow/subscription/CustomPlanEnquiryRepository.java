package com.eduflow.subscription;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomPlanEnquiryRepository extends JpaRepository<CustomPlanEnquiry, Long> {
    List<CustomPlanEnquiry> findAllByOrderByCreatedAtDesc();
}
