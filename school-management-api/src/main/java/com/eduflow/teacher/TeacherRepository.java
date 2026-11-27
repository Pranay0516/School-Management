package com.eduflow.teacher;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {
    List<Teacher> findByNameContainingIgnoreCaseOrSubjectContainingIgnoreCaseOrDepartmentContainingIgnoreCase(
            String name, String subject, String department);
    long countByStatus(String status);
    boolean existsByDepartmentIgnoreCaseAndSchool_Id(String department, Long schoolId);
    long countByDepartmentIgnoreCaseAndSchool_Id(String department, Long schoolId);

    @Modifying
    @Query("""
            update Teacher teacher
            set teacher.department = :newName
            where teacher.department = :oldName and teacher.school.id = :schoolId
            """)
    int renameDepartment(
            @Param("oldName") String oldName,
            @Param("newName") String newName,
            @Param("schoolId") Long schoolId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select teacher from Teacher teacher where teacher.id = :id")
    Optional<Teacher> findByIdForUpdate(@Param("id") Long id);
}
