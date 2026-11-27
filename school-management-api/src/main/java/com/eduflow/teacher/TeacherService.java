package com.eduflow.teacher;

import jakarta.persistence.EntityNotFoundException;
import com.eduflow.school.SchoolIdGenerator;
import com.eduflow.school.SchoolIdSequence;
import com.eduflow.school.SchoolDepartmentRepository;
import com.eduflow.tenant.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TeacherService {

    private final TeacherRepository repo;
    private final SchoolIdGenerator ids;
    private final SchoolDepartmentRepository departments;

    public TeacherService(
            TeacherRepository repo, SchoolIdGenerator ids, SchoolDepartmentRepository departments) {
        this.repo = repo;
        this.ids = ids;
        this.departments = departments;
    }

    public List<Teacher> findAll(String search) {
        if (search != null && !search.isBlank()) {
            return repo.findByNameContainingIgnoreCaseOrSubjectContainingIgnoreCaseOrDepartmentContainingIgnoreCase(
                    search, search, search);
        }
        return repo.findAll();
    }

    public Teacher findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Teacher not found: " + id));
    }

    @Transactional
    public Teacher create(Teacher teacher) {
        validateDepartment(teacher.department);
        teacher.employeeId = ids.nextId(TenantContext.requireSchoolId(), SchoolIdSequence.MemberRole.TEACHER);
        if (teacher.status == null || teacher.status.isBlank()) {
            teacher.status = "ACTIVE";
        }
        return repo.save(teacher);
    }

    @Transactional
    public Teacher update(Long id, Teacher incoming) {
        validateDepartment(incoming.department);
        Teacher existing = findById(id);
        existing.name      = incoming.name;
        existing.subject   = incoming.subject;
        existing.department = incoming.department;
        existing.className = incoming.className;
        existing.phone     = incoming.phone;
        existing.email     = incoming.email;
        existing.dateOfBirth = incoming.dateOfBirth != null ? incoming.dateOfBirth : existing.dateOfBirth;
        existing.status    = incoming.status != null ? incoming.status : existing.status;
        return repo.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Teacher not found: " + id);
        }
        repo.deleteById(id);
    }

    public long countActive() {
        return repo.countByStatus("ACTIVE");
    }

    private void validateDepartment(String departmentName) {
        if (departmentName == null || departmentName.isBlank()) return;
        if (!departments.existsByNameIgnoreCaseAndSchool_Id(
                departmentName.trim(), TenantContext.requireSchoolId())) {
            throw new IllegalArgumentException("Select a department that exists in this school.");
        }
    }
}
