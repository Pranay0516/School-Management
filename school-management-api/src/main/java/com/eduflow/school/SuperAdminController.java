package com.eduflow.school;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/super-admin/schools")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminController {
    private final SchoolOnboardingService onboarding;

    public SuperAdminController(SchoolOnboardingService onboarding) {
        this.onboarding = onboarding;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SchoolOnboardingService.SchoolCreated createSchool(
            @Valid @RequestBody SchoolOnboardingService.CreateSchoolRequest request) {
        return onboarding.createSchool(request);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SchoolOnboardingService.SchoolCreated createSchoolWithLogo(
            @Valid @RequestPart("school") SchoolOnboardingService.CreateSchoolRequest request,
            @RequestPart(value = "logo", required = false) MultipartFile logo) {
        return onboarding.createSchool(request, logo);
    }

    @GetMapping
    public List<SchoolOnboardingService.SchoolSummary> listSchools() {
        return onboarding.listSchools();
    }

    @PutMapping("/{schoolId}/status")
    public SchoolOnboardingService.SchoolSummary setSchoolStatus(
            @PathVariable Long schoolId,
            @Valid @RequestBody SchoolOnboardingService.SchoolStatusRequest request) {
        return onboarding.setSchoolActive(schoolId, request.active());
    }

    @PutMapping("/{schoolId}/admin-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeAdminPassword(
            @PathVariable Long schoolId,
            @Valid @RequestBody SchoolOnboardingService.ChangeAdminPasswordRequest request) {
        onboarding.changeAdminPassword(schoolId, request.password());
    }
}
