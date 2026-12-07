package com.eduflow.student;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long> {
    List<Student> findByNameContainingIgnoreCaseOrAdmissionNoContainingIgnoreCase(String name, String admissionNo);
    long countByStatus(String status);
    long countBySchool_Id(Long schoolId);

    @Query("""
            select student.school.id as schoolId, count(student.id) as studentCount
            from Student student
            group by student.school.id
            """)
    List<SchoolStudentCount> countStudentsBySchool();

    interface SchoolStudentCount {
        Long getSchoolId();
        long getStudentCount();
    }
}
