package com.eduflow.school;

import com.eduflow.auth.AccountPrincipal;
import com.eduflow.auth.UserAccount;
import com.eduflow.teacher.TeacherRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolDepartmentServiceTest {
    @Mock
    private SchoolDepartmentRepository departments;

    @Mock
    private TeacherRepository teachers;

    private SchoolDepartmentService service;

    @BeforeEach
    void setUp() {
        service = new SchoolDepartmentService(departments, teachers);
        UserAccount admin = new UserAccount(
                "admin@example.test", "ADM-0001", "admin@example.test", "hash",
                UserAccount.Role.ADMIN, "School Admin", School.reference(7L), null, null);
        AccountPrincipal principal = new AccountPrincipal(admin);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        principal, "n/a", principal.getAuthorities()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void renamingADepartmentAlsoRenamesTeacherAssignments() {
        SchoolDepartment department = new SchoolDepartment("Maths", "Core subject");
        when(departments.findById(4L)).thenReturn(Optional.of(department));
        when(departments.findAll()).thenReturn(List.of(department));
        when(teachers.countByDepartmentIgnoreCaseAndSchool_Id("Mathematics", 7L)).thenReturn(2L);

        SchoolDepartmentController.DepartmentResponse response = service.update(
                4L, new SchoolDepartmentController.DepartmentRequest("Mathematics", "Core subject"));

        assertEquals("Mathematics", response.name());
        assertEquals(2, response.teacherCount());
        verify(teachers).renameDepartment("Maths", "Mathematics", 7L);
    }

    @Test
    void refusesToDeleteDepartmentWithAssignedTeachers() {
        SchoolDepartment department = new SchoolDepartment("Science", null);
        when(departments.findById(5L)).thenReturn(Optional.of(department));
        when(teachers.existsByDepartmentIgnoreCaseAndSchool_Id("Science", 7L)).thenReturn(true);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> service.delete(5L));

        assertEquals("Reassign teachers before deleting this department.", error.getMessage());
        verify(departments, never()).delete(any(SchoolDepartment.class));
    }
}
