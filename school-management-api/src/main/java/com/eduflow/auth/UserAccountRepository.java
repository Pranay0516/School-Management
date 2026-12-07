package com.eduflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    @EntityGraph(attributePaths = {"teacher", "student", "school"})
    Optional<UserAccount> findByUsernameIgnoreCase(String username);
    @EntityGraph(attributePaths = {"teacher", "student", "school"})
    Optional<UserAccount> findByCustomIdIgnoreCase(String customId);
    @EntityGraph(attributePaths = {"teacher", "student", "school"})
    java.util.List<UserAccount> findAllByEmailIgnoreCase(String email);
    Optional<UserAccount> findBySchool_IdAndRole(Long schoolId, UserAccount.Role role);
    long countBySchool_Id(Long schoolId);
    long countBySchool_IdAndRole(Long schoolId, UserAccount.Role role);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByTeacher_Id(Long teacherId);
    java.util.Optional<UserAccount> findByTeacher_Id(Long teacherId);
    java.util.Optional<UserAccount> findByStudent_Id(Long studentId);

    @EntityGraph(attributePaths = {"teacher", "student", "school"})
    java.util.List<UserAccount> findAllByRole(UserAccount.Role role);

    @Query("""
            select account.school.id as schoolId, account.role as role, count(account.id) as accountCount
            from UserAccount account
            where account.school is not null
            group by account.school.id, account.role
            """)
    java.util.List<SchoolRoleCount> countAccountsBySchoolAndRole();

    interface SchoolRoleCount {
        Long getSchoolId();
        UserAccount.Role getRole();
        long getAccountCount();
    }
}
