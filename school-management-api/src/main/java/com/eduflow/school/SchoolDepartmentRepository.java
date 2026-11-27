package com.eduflow.school;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolDepartmentRepository extends JpaRepository<SchoolDepartment, Long> {
    boolean existsByNameIgnoreCaseAndSchool_Id(String name, Long schoolId);
}
