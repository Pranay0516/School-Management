package com.eduflow.school;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SchoolRepository extends JpaRepository<School, Long> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsBySubdomainIgnoreCase(String subdomain);
    boolean existsBySubdomainIsNullAndCodeIgnoreCase(String code);
    Optional<School> findByIdAndActiveTrue(Long id);
    Optional<School> findByCodeIgnoreCaseAndActiveTrue(String code);
    Optional<School> findBySubdomainIgnoreCaseAndActiveTrue(String subdomain);
    Optional<School> findBySubdomainIsNullAndCodeIgnoreCaseAndActiveTrue(String code);
}
