package com.eduflow.school;

import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/school-branding")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSchoolBrandingController {
    private final SchoolBrandingService branding;

    public AdminSchoolBrandingController(SchoolBrandingService branding) {
        this.branding = branding;
    }

    @GetMapping
    public SchoolBrandingService.Branding getBranding() {
        return branding.currentSchoolBranding();
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SchoolBrandingService.Branding updateBranding(
            @RequestParam("schoolName") String schoolName,
            @RequestParam(value = "logo", required = false) MultipartFile logo,
            @RequestParam(value = "removeLogo", defaultValue = "false") boolean removeLogo) {
        return branding.updateSchoolBranding(schoolName, logo, removeLogo);
    }
}
