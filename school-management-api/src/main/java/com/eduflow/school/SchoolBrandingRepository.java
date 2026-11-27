package com.eduflow.school;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SchoolBrandingRepository extends JpaRepository<SchoolBrandingRecord, Long> {
    Optional<SchoolBrandingRecord> findBySchool_Id(Long schoolId);
}
