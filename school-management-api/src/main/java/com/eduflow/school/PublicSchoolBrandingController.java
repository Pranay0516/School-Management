package com.eduflow.school;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/branding")
public class PublicSchoolBrandingController {
    private final SchoolBrandingService branding;

    public PublicSchoolBrandingController(SchoolBrandingService branding) {
        this.branding = branding;
    }

    @GetMapping("/{subdomain}")
    public SchoolBrandingService.Branding branding(@PathVariable String subdomain) {
        return branding.publicBranding(subdomain);
    }

    @GetMapping("/{subdomain}/logo")
    public ResponseEntity<byte[]> logo(@PathVariable String subdomain) {
        SchoolBrandingService.Logo logo = branding.publicLogo(subdomain);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(logo.contentType()))
                .cacheControl(CacheControl.noCache())
                .body(logo.data());
    }
}
