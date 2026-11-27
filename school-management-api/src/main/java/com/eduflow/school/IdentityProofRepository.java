package com.eduflow.school;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IdentityProofRepository extends JpaRepository<IdentityProofRecord, Long> {
    void deleteByAccount_Id(Long accountId);

    @EntityGraph(attributePaths = "account")
    List<IdentityProofRecord> findAllByAccount_School_Id(Long schoolId);

    Optional<IdentityProofRecord> findByAccount_School_IdAndAccount_CustomId(Long schoolId, String customId);
}
