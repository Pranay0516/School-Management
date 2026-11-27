package com.eduflow.student;

import jakarta.persistence.EntityNotFoundException;
import com.eduflow.auth.UserAccountRepository;
import com.eduflow.school.IdentityProofRepository;
import com.eduflow.school.SchoolIdGenerator;
import com.eduflow.school.SchoolIdSequence;
import com.eduflow.tenant.TenantContext;
import com.eduflow.subscription.SubscriptionEntitlementService;
import com.eduflow.subscription.PlanFeature;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository repo;
    private final SchoolIdGenerator ids;
    private final SubscriptionEntitlementService entitlements;
    private final UserAccountRepository accounts;
    private final IdentityProofRepository identityProofs;

    public StudentService(
            StudentRepository repo, SchoolIdGenerator ids, SubscriptionEntitlementService entitlements,
            UserAccountRepository accounts, IdentityProofRepository identityProofs) {
        this.repo = repo;
        this.ids = ids;
        this.entitlements = entitlements;
        this.accounts = accounts;
        this.identityProofs = identityProofs;
    }

    public List<Student> findAll(String search) {
        assertStudentManagement();
        if (search != null && !search.isBlank()) {
            return repo.findByNameContainingIgnoreCaseOrAdmissionNoContainingIgnoreCase(search, search);
        }
        return repo.findAll();
    }

    public Student findById(Long id) {
        assertStudentManagement();
        return repo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Student not found: " + id));
    }

    @Transactional
    public Student create(Student student) {
        assertStudentManagement();
        if (student.status == null || student.status.isBlank()) {
            student.status = "ACTIVE";
        }
        if ("ACTIVE".equalsIgnoreCase(student.status)) {
            entitlements.assertStudentCapacity(
                    TenantContext.requireSchoolId(), () -> repo.countByStatus("ACTIVE"));
        }
        student.admissionNo = ids.nextId(TenantContext.requireSchoolId(), SchoolIdSequence.MemberRole.STUDENT);
        return repo.save(student);
    }

    @Transactional
    public Student update(Long id, Student incoming) {
        assertStudentManagement();
        Student existing = findById(id);
        if (!"ACTIVE".equalsIgnoreCase(existing.status)
                && "ACTIVE".equalsIgnoreCase(incoming.status)) {
            entitlements.assertStudentCapacity(
                    TenantContext.requireSchoolId(), () -> repo.countByStatus("ACTIVE"));
        }
        existing.name        = incoming.name;
        existing.className   = incoming.className;
        existing.section     = incoming.section;
        existing.parentName  = incoming.parentName;
        existing.parentRelationship = incoming.parentRelationship;
        existing.parentPhone = incoming.parentPhone;
        existing.address     = incoming.address;
        existing.gender      = incoming.gender;
        existing.dateOfBirth = incoming.dateOfBirth != null ? incoming.dateOfBirth : existing.dateOfBirth;
        existing.status      = incoming.status != null ? incoming.status : existing.status;
        return repo.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        assertStudentManagement();
        Student student = findById(id);
        accounts.findByStudent_Id(student.id).ifPresent(account -> {
            identityProofs.deleteByAccount_Id(account.getId());
            accounts.delete(account);
            accounts.flush();
        });
        repo.deleteById(id);
    }

    public long countActive() {
        assertStudentManagement();
        return repo.countByStatus("ACTIVE");
    }

    private void assertStudentManagement() {
        entitlements.assertFeatureEnabled(TenantContext.requireSchoolId(), PlanFeature.STUDENT_MANAGEMENT);
    }
}
