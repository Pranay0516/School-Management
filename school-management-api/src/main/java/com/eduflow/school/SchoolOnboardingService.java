package com.eduflow.school;

import com.eduflow.auth.UserAccount;
import com.eduflow.auth.UserAccountRepository;
import com.eduflow.dashboard.SchoolProfile;
import com.eduflow.dashboard.SchoolProfileRepository;
import com.eduflow.menu.Menu;
import com.eduflow.menu.MenuRepository;
import com.eduflow.teacher.Teacher;
import com.eduflow.teacher.TeacherRepository;
import com.eduflow.student.Student;
import com.eduflow.student.StudentRepository;
import com.eduflow.tenant.TenantContext;
import com.eduflow.subscription.SubscriptionEntitlementService;
import com.eduflow.subscription.PlanFeature;
import com.eduflow.subscription.SchoolSubscription;
import com.eduflow.subscription.SchoolSubscriptionRepository;
import com.eduflow.subscription.SubscriptionStatus;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.math.BigDecimal;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SchoolOnboardingService {
    private final SchoolRepository schools;
    private final SchoolIdSequenceRepository sequences;
    private final SchoolIdGenerator ids;
    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final SchoolProfileRepository profiles;
    private final MenuRepository menus;
    private final TeacherRepository teachers;
    private final SchoolDepartmentRepository departments;
    private final StudentRepository students;
    private final SchoolSubscriptionRepository subscriptions;
    private final SchoolBrandingService branding;
    private final SubscriptionEntitlementService entitlements;
    private final IdentityProofService identityProofs;

    public SchoolOnboardingService(
            SchoolRepository schools,
            SchoolIdSequenceRepository sequences,
            SchoolIdGenerator ids,
            UserAccountRepository accounts,
            PasswordEncoder passwordEncoder,
            SchoolProfileRepository profiles,
            MenuRepository menus,
            TeacherRepository teachers,
            SchoolDepartmentRepository departments,
            StudentRepository students,
            SchoolSubscriptionRepository subscriptions,
            SchoolBrandingService branding,
            SubscriptionEntitlementService entitlements,
            IdentityProofService identityProofs) {
        this.schools = schools;
        this.sequences = sequences;
        this.ids = ids;
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.profiles = profiles;
        this.menus = menus;
        this.teachers = teachers;
        this.departments = departments;
        this.students = students;
        this.subscriptions = subscriptions;
        this.branding = branding;
        this.entitlements = entitlements;
        this.identityProofs = identityProofs;
    }

    @Transactional
    public SchoolCreated createSchool(
            CreateSchoolRequest request, MultipartFile logo, MultipartFile adminIdentityProof) {
        String code = request.schoolCode().trim().toUpperCase();
        String subdomain = normalizeSubdomain(request.subdomain());
        if (schools.existsByCodeIgnoreCase(code)) {
            throw new IllegalArgumentException("That school code is already registered.");
        }
        if (schools.existsBySubdomainIgnoreCase(subdomain)
                || schools.existsBySubdomainIsNullAndCodeIgnoreCase(subdomain)) {
            throw new IllegalArgumentException("That school subdomain is already registered.");
        }
        School school = schools.saveAndFlush(
                new School(request.schoolName().trim(), code, subdomain, request.city().trim()));
        branding.addLogoToSchool(school, logo);
        for (SchoolIdSequence.MemberRole role : SchoolIdSequence.MemberRole.values()) {
            sequences.save(new SchoolIdSequence(school, role, SchoolIdGenerator.initialValue(role)));
        }
        sequences.flush();

        String adminEmail = request.adminEmail().trim().toLowerCase();
        String customId = ids.nextId(school.getId(), SchoolIdSequence.MemberRole.ADMIN);
        UserAccount primaryAdmin = accounts.save(new UserAccount(
                adminEmail, customId, adminEmail,
                passwordEncoder.encode(request.adminPassword()),
                UserAccount.Role.ADMIN, request.adminName().trim(), school, null, null));
        primaryAdmin.setPhone(request.adminPhone().trim());
        identityProofs.save(primaryAdmin, request.adminGovernmentIdType(),
                request.adminGovernmentIdNumber(), adminIdentityProof);

        SchoolProfile profile = new SchoolProfile();
        profile.schoolName = school.getName();
        profile.seatCapacity = 0;
        profile.setSchool(school);
        profiles.save(profile);
        seedSchoolMenus(school);
        return new SchoolCreated(school.getId(), school.getName(), school.getCode(),
                school.getSubdomain(), school.getCity(), school.isActive(),
                primaryAdmin.getCustomId(), primaryAdmin.getEmail());
    }

    @Transactional(readOnly = true)
    public List<SchoolSummary> listSchools() {
        Map<Long, String> adminCustomIds = accounts.findAllByRole(UserAccount.Role.ADMIN).stream()
                .filter(account -> account.getSchool() != null)
                .collect(Collectors.toMap(
                        account -> account.getSchool().getId(),
                        UserAccount::getCustomId,
                        (first, ignored) -> first));
        return schools.findAll().stream().map(school -> new SchoolSummary(
                school.getId(), school.getName(), school.getCode(), school.getSubdomain(),
                school.getCity(), school.isActive(),
                adminCustomIds.get(school.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public SchoolDetails schoolDetails(Long schoolId) {
        School school = schools.findById(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("School not found."));
        long studentCount = students.countBySchool_Id(schoolId);
        long userCount = accounts.countBySchool_Id(schoolId);
        long adminAccountCount = accounts.countBySchool_IdAndRole(schoolId, UserAccount.Role.ADMIN);
        long teacherAccountCount = accounts.countBySchool_IdAndRole(schoolId, UserAccount.Role.TEACHER);
        long studentAccountCount = accounts.countBySchool_IdAndRole(schoolId, UserAccount.Role.STUDENT);

        SchoolSubscription subscription = subscriptions.findBySchool_Id(schoolId).orElse(null);
        BigDecimal monthlyTotal = subscription == null || subscription.getMonthlyPricePerStudent() == null
                ? null
                : subscription.getMonthlyPricePerStudent()
                        .multiply(BigDecimal.valueOf(subscription.getStudentCount()));
        BigDecimal amountDue = monthlyTotal != null && subscription != null
                && subscription.getStatus() == SubscriptionStatus.PENDING ? monthlyTotal : null;

        return new SchoolDetails(
                school.getId(), school.getName(), school.getCode(), school.getSubdomain(), school.getCity(),
                school.isActive(), studentCount, userCount, adminAccountCount, teacherAccountCount,
                studentAccountCount,
                subscription == null ? null : subscription.getPlanCode(),
                subscription == null ? null : subscription.getStatus(),
                subscription == null ? null : subscription.getStudentCount(),
                monthlyTotal, amountDue, "INR");
    }

    @Transactional
    public SchoolSummary setSchoolActive(Long schoolId, boolean active) {
        School school = schools.findById(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("School not found."));
        school.setActive(active);
        return new SchoolSummary(school.getId(), school.getName(), school.getCode(), school.getSubdomain(),
                school.getCity(),
                school.isActive(), accounts.findBySchool_IdAndRole(schoolId, UserAccount.Role.ADMIN)
                        .map(UserAccount::getCustomId).orElse(null));
    }

    @Transactional
    public void changeAdminPassword(Long schoolId, String password) {
        UserAccount admin = accounts.findBySchool_IdAndRole(schoolId, UserAccount.Role.ADMIN)
                .orElseThrow(() -> new EntityNotFoundException("Primary school admin not found."));
        admin.updatePasswordHash(passwordEncoder.encode(password));
    }

    private String normalizeSubdomain(String value) {
        if (value == null || !value.matches("(?i)[a-z0-9](?:[a-z0-9-]{0,30}[a-z0-9])")) {
            throw new IllegalArgumentException(
                    "Subdomain must be 2-32 letters, numbers, or hyphens, and cannot start or end with a hyphen.");
        }
        String subdomain = value.toLowerCase(java.util.Locale.ROOT);
        if (Set.of("www", "api", "app", "admin", "superadmin", "localhost").contains(subdomain)) {
            throw new IllegalArgumentException("That subdomain is reserved.");
        }
        return subdomain;
    }

    @Transactional
    public MemberCreated createMember(CreateMemberRequest request, MultipartFile identityProof) {
        Long schoolId = TenantContext.requireSchoolId();
        School school = schools.findByIdAndActiveTrue(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("School not found or inactive."));
        String email = request.email().trim().toLowerCase();
        if (accounts.existsByUsernameIgnoreCase(email) || accounts.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("That login email is already in use.");
        }
        SchoolIdSequence.MemberRole sequenceRole = request.parsedRole();
        if (sequenceRole == SchoolIdSequence.MemberRole.TEACHER) {
            entitlements.assertFeatureEnabled(schoolId, PlanFeature.STAFF_MANAGEMENT);
            requireTeacherDetails(request);
        }
        if (sequenceRole == SchoolIdSequence.MemberRole.STUDENT) {
            entitlements.assertFeatureEnabled(schoolId, PlanFeature.STUDENT_MANAGEMENT);
            entitlements.assertStudentCapacity(schoolId, () -> students.countByStatus("ACTIVE"));
            requireStudentDetails(request);
        }
        requirePhoneAndIdentity(request.phone(), request.governmentIdType(), request.governmentIdNumber());
        String customId = ids.nextId(schoolId, sequenceRole);
        String hashedPassword = passwordEncoder.encode(request.password());
        if (sequenceRole == SchoolIdSequence.MemberRole.TEACHER) {
            validateDepartment(request.department(), schoolId);
            Teacher teacher = new Teacher();
            teacher.employeeId = customId;
            teacher.name = request.name().trim();
            teacher.email = email;
            teacher.phone = request.phone();
            teacher.subject = request.subject();
            teacher.department = request.department();
            teacher.className = request.className();
            teacher.dateOfBirth = request.dateOfBirth();
            teacher.qualification = request.qualification();
            teacher.joiningDate = request.joiningDate();
            teacher.address = request.address();
            teacher.setSchool(school);
            Teacher saved = teachers.save(teacher);
            UserAccount account = accounts.save(new UserAccount(email, customId, email,
                    hashedPassword, UserAccount.Role.TEACHER, request.name().trim(), school, saved, null));
            account.setPhone(request.phone().trim());
            identityProofs.save(account, request.governmentIdType(),
                    request.governmentIdNumber(), identityProof);
            return new MemberCreated(account.getCustomId(), account.getUsername(), account.getRole(),
                    request.name().trim(), email);
        }
        if (sequenceRole == SchoolIdSequence.MemberRole.STUDENT) {
            Student student = new Student();
            student.admissionNo = customId;
            student.name = request.name().trim();
            student.email = email;
            student.className = request.className();
            student.section = request.section();
            student.parentName = request.parentName();
            student.parentRelationship = request.parentRelationship();
            student.parentPhone = request.parentPhone();
            student.dateOfBirth = request.dateOfBirth();
            student.gender = request.gender();
            student.address = request.address();
            student.setSchool(school);
            Student saved = students.save(student);
            UserAccount account = accounts.save(new UserAccount(email, customId, email,
                    hashedPassword, UserAccount.Role.STUDENT, request.name().trim(), school, null, saved));
            account.setPhone(request.phone().trim());
            identityProofs.save(account, request.governmentIdType(),
                    request.governmentIdNumber(), identityProof);
            return new MemberCreated(account.getCustomId(), account.getUsername(), account.getRole(),
                    request.name().trim(), email);
        }
        throw new AccessDeniedException("School admins can only onboard teachers and students.");
    }

    private static void requirePhoneAndIdentity(
            String phone, GovernmentIdType idType, String idNumber) {
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("A contact phone number is required.");
        }
        if (idType == null || idNumber == null || idNumber.isBlank()) {
            throw new IllegalArgumentException("Government ID type and number are required.");
        }
    }

    private static void requireTeacherDetails(CreateMemberRequest request) {
        if (request.subject() == null || request.subject().isBlank()) {
            throw new IllegalArgumentException("Teacher subject is required.");
        }
    }

    private static void requireStudentDetails(CreateMemberRequest request) {
        if (request.dateOfBirth() == null) {
            throw new IllegalArgumentException("Student date of birth is required.");
        }
        if (request.parentName() == null || request.parentName().isBlank()
                || request.parentPhone() == null || request.parentPhone().isBlank()) {
            throw new IllegalArgumentException("Parent or guardian name and phone are required for students.");
        }
        if (request.address() == null || request.address().isBlank()) {
            throw new IllegalArgumentException("Student address is required.");
        }
    }

    private void validateDepartment(String departmentName, Long schoolId) {
        if (departmentName == null || departmentName.isBlank()) return;
        if (!departments.existsByNameIgnoreCaseAndSchool_Id(departmentName.trim(), schoolId)) {
            throw new IllegalArgumentException("Select a department that exists in this school.");
        }
    }

    @Transactional(readOnly = true)
    public List<MemberSummary> listMembers() {
        Long schoolId = TenantContext.requireSchoolId();
        List<MemberSummary> members = new java.util.ArrayList<>();
        Map<String, IdentityProofService.IdentityMetadata> identities =
                identityProofs.metadataForSchool(schoolId);
        if (entitlements.isFeatureEnabled(schoolId, PlanFeature.STAFF_MANAGEMENT)) {
            Map<Long, String> teacherUsernames = accounts.findAllByRole(UserAccount.Role.TEACHER).stream()
                    .filter(account -> account.getTeacher() != null)
                    .collect(Collectors.toMap(account -> account.getTeacher().getId(),
                            UserAccount::getUsername, (first, ignored) -> first));
            teachers.findAll().forEach(teacher -> members.add(new MemberSummary(
                    teacher.employeeId, teacherUsernames.get(teacher.id), "TEACHER",
                    teacher.name, teacher.email, teacher.subject, teacher.className,
                    identities.get(teacher.employeeId) == null ? null
                            : identities.get(teacher.employeeId).maskedId())));
        }
        if (entitlements.isFeatureEnabled(schoolId, PlanFeature.STUDENT_MANAGEMENT)) {
            Map<Long, String> studentUsernames = accounts.findAllByRole(UserAccount.Role.STUDENT).stream()
                    .filter(account -> account.getStudent() != null)
                    .collect(Collectors.toMap(account -> account.getStudent().id,
                            UserAccount::getUsername, (first, ignored) -> first));
            students.findAll().forEach(student -> members.add(new MemberSummary(
                    student.admissionNo, studentUsernames.get(student.id), "STUDENT",
                    student.name, student.email, null, student.className,
                    identities.get(student.admissionNo) == null ? null
                            : identities.get(student.admissionNo).maskedId())));
        }
        return members.stream().sorted(java.util.Comparator.comparing(MemberSummary::customId)).toList();
    }

    private void seedSchoolMenus(School school) {
        menus.save(createMenu(school, "Dashboard", "/", "⌂", "Operations", 0,
                Set.of("ADMIN", "TEACHER", "STUDENT")));
        menus.save(createMenu(school, "Students", "/students", "♙", "Students", 1, Set.of("ADMIN", "TEACHER")));
        menus.save(createMenu(school, "Attendance", "/attendance", "✓", "Academics", 2,
                Set.of("ADMIN", "TEACHER", "STUDENT")));
        menus.save(createMenu(school, "Examinations", "/exams", "▣", "Academics", 3,
                Set.of("ADMIN", "TEACHER", "STUDENT")));
        menus.save(createMenu(school, "Exam Papers", "/exam-papers", "▤", "Academics", 4, Set.of("ADMIN", "TEACHER")));
        menus.save(createMenu(school, "Fees", "/fees", "₹", "Finance", 5, Set.of("ADMIN", "STUDENT")));
        menus.save(createMenu(school, "Menu Management", "/menu-management", "⚙", "Admin", 6, Set.of("ADMIN")));
    }

    private Menu createMenu(School school, String title, String route, String icon, String category, int order,
                            Set<String> roles) {
        Menu menu = new Menu();
        menu.title = title;
        menu.route = route;
        menu.icon = icon;
        menu.category = category;
        menu.displayOrder = order;
        menu.active = true;
        menu.roles = roles;
        menu.setSchool(school);
        return menu;
    }

    public record CreateSchoolRequest(
            @NotBlank @Size(max = 120) String schoolName,
            @NotBlank @Pattern(regexp = "[A-Za-z0-9]{2,12}") String schoolCode,
            @NotBlank @Size(min = 2, max = 32)
            @Pattern(regexp = "(?i)[a-z0-9](?:[a-z0-9-]{0,30}[a-z0-9])")
            String subdomain,
            @NotBlank @Size(max = 120) String city,
            @NotBlank @Size(max = 120) String adminName,
            @NotBlank @Email @Size(max = 191) String adminEmail,
            @NotBlank @Size(min = 8, max = 72) String adminPassword,
            @NotBlank @Size(max = 32) String adminPhone,
            @NotNull GovernmentIdType adminGovernmentIdType,
            @NotBlank @Size(min = 4, max = 32) String adminGovernmentIdNumber) {}

    public record CreateMemberRequest(
            @NotBlank @Size(max = 120) String name,
            @Email @NotBlank @Size(max = 191) String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            @NotBlank String role,
            String phone,
            String subject,
            String department,
            String className,
            String section,
            String parentName,
            String parentPhone,
            LocalDate dateOfBirth,
            String gender,
            String parentRelationship,
            String address,
            String qualification,
            LocalDate joiningDate,
            @NotNull GovernmentIdType governmentIdType,
            @NotBlank @Size(min = 4, max = 32) String governmentIdNumber) {
        public SchoolIdSequence.MemberRole parsedRole() {
            try {
                return SchoolIdSequence.MemberRole.valueOf(role.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Role must be TEACHER or STUDENT.");
            }
        }
    }

    public record SchoolCreated(Long schoolId, String schoolName, String schoolCode, String subdomain,
                                String city, boolean active,
                                String adminCustomId, String adminEmail) {}
    public record SchoolSummary(
            Long schoolId, String schoolName, String schoolCode, String subdomain, String city,
            boolean active, String adminCustomId) {}
    public record SchoolDetails(
            Long schoolId, String schoolName, String schoolCode, String subdomain, String city,
            boolean active, long studentCount, long userCount, long adminAccountCount,
            long teacherAccountCount, long studentAccountCount, com.eduflow.subscription.PlanCode planCode,
            SubscriptionStatus subscriptionStatus, Integer subscriptionStudentCount,
            BigDecimal monthlyTotal, BigDecimal amountDue, String currency) {}
    public record SchoolStatusRequest(boolean active) {}
    public record ChangeAdminPasswordRequest(@NotBlank @Size(min = 8, max = 72) String password) {}
    public record MemberCreated(
            String customId, String username, UserAccount.Role role, String name, String email) {}
    public record MemberSummary(
            String customId, String username, String role, String name, String email,
            String subject, String className, String maskedGovernmentId) {}
}
