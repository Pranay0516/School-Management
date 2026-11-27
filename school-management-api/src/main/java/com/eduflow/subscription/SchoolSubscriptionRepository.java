package com.eduflow.subscription;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SchoolSubscriptionRepository extends JpaRepository<SchoolSubscription, Long> {
    @EntityGraph(attributePaths = "school")
    List<SchoolSubscription> findAllByOrderByUpdatedAtDesc();

    Optional<SchoolSubscription> findBySchool_Id(Long schoolId);
}
