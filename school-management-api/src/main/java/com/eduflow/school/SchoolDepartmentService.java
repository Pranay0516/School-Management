package com.eduflow.school;

import com.eduflow.teacher.Teacher;
import com.eduflow.teacher.TeacherRepository;
import com.eduflow.tenant.TenantContext;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class SchoolDepartmentService {
    private final SchoolDepartmentRepository departments;
    private final TeacherRepository teachers;

    public SchoolDepartmentService(
            SchoolDepartmentRepository departments, TeacherRepository teachers) {
        this.departments = departments;
        this.teachers = teachers;
    }

    public List<SchoolDepartmentController.DepartmentResponse> list() {
        Long schoolId = TenantContext.requireSchoolId();
        List<SchoolDepartment> records = departments.findAll();
        Map<String, SchoolDepartment> byNormalizedName = records.stream()
                .collect(Collectors.toMap(
                        department -> normalize(department.getName()),
                        Function.identity(),
                        (first, ignored) -> first));

        for (Teacher teacher : teachers.findAll()) {
            String assignedName = teacher.department == null ? "" : teacher.department.trim();
            if (!assignedName.isEmpty()
                    && !byNormalizedName.containsKey(normalize(assignedName))) {
                SchoolDepartment created = departments.save(
                        new SchoolDepartment(assignedName, null));
                byNormalizedName.put(normalize(assignedName), created);
            }
        }

        return departments.findAll().stream()
                .sorted((left, right) -> left.getName().compareToIgnoreCase(right.getName()))
                .map(department -> response(department, schoolId))
                .toList();
    }

    public SchoolDepartmentController.DepartmentResponse create(
            SchoolDepartmentController.DepartmentRequest request) {
        Long schoolId = TenantContext.requireSchoolId();
        String name = request.name().trim();
        ensureUniqueName(name, schoolId, null);
        SchoolDepartment department = departments.save(
                new SchoolDepartment(name, cleanDescription(request.description())));
        return response(department, schoolId);
    }

    public SchoolDepartmentController.DepartmentResponse update(
            Long id, SchoolDepartmentController.DepartmentRequest request) {
        Long schoolId = TenantContext.requireSchoolId();
        SchoolDepartment department = findById(id);
        String oldName = department.getName();
        String newName = request.name().trim();
        ensureUniqueName(newName, schoolId, id);
        department.update(newName, cleanDescription(request.description()));
        if (!oldName.equals(newName)) {
            teachers.renameDepartment(oldName, newName, schoolId);
        }
        return response(department, schoolId);
    }

    public void delete(Long id) {
        SchoolDepartment department = findById(id);
        if (teachers.existsByDepartmentIgnoreCaseAndSchool_Id(
                department.getName(), TenantContext.requireSchoolId())) {
            throw new IllegalArgumentException(
                    "Reassign teachers before deleting this department.");
        }
        departments.delete(department);
    }

    private SchoolDepartment findById(Long id) {
        return departments.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Department not found."));
    }

    private void ensureUniqueName(String name, Long schoolId, Long ignoredId) {
        boolean duplicate = departments.findAll().stream()
                .anyMatch(existing -> !java.util.Objects.equals(existing.getId(), ignoredId)
                        && normalize(existing.getName()).equals(normalize(name)));
        if (duplicate) {
            throw new IllegalArgumentException("A department with that name already exists.");
        }
        if (ignoredId == null && departments.existsByNameIgnoreCaseAndSchool_Id(name, schoolId)) {
            throw new IllegalArgumentException("A department with that name already exists.");
        }
    }

    private SchoolDepartmentController.DepartmentResponse response(
            SchoolDepartment department, Long schoolId) {
        long teacherCount = teachers.countByDepartmentIgnoreCaseAndSchool_Id(
                department.getName(), schoolId);
        return new SchoolDepartmentController.DepartmentResponse(
                department.getId(), department.getName(), department.getDescription(), teacherCount);
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static String cleanDescription(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
