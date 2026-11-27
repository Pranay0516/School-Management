package com.eduflow.subscription;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface SchoolSubscriptionRepository extends JpaRepository<SchoolSubscription, Long> {
    @EntityGraph(attributePaths = "school")
    List<SchoolSubscription> findAllByOrderByUpdatedAtDesc();

    Optional<SchoolSubscription> findBySchool_Id(Long schoolId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select subscription from SchoolSubscription subscription where subscription.school.id = :schoolId")
    Optional<SchoolSubscription> findBySchoolIdForUpdate(@Param("schoolId") Long schoolId);
}
