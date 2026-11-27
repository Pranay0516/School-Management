package com.eduflow.school;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/members")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMembersController {
    private final SchoolOnboardingService onboarding;

    public AdminMembersController(SchoolOnboardingService onboarding) {
        this.onboarding = onboarding;
    }

    @GetMapping
    public List<SchoolOnboardingService.MemberSummary> listMembers() {
        return onboarding.listMembers();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SchoolOnboardingService.MemberCreated createMember(
            @Valid @RequestPart("member") SchoolOnboardingService.CreateMemberRequest request,
            @RequestPart("identityProof") MultipartFile identityProof) {
        return onboarding.createMember(request, identityProof);
    }
}
