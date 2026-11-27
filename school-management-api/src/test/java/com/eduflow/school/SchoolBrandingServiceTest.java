package com.eduflow.school;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchoolBrandingServiceTest {
    @Test
    void returnsSchoolNameAndNoLogoForSchoolUsingDefaultBranding() {
        SchoolRepository schools = mock(SchoolRepository.class);
        SchoolBrandingRepository brandingRepository = mock(SchoolBrandingRepository.class);
        School school = new School("Riverdale Academy", "RIVERDALE", "Hyderabad");
        when(schools.findBySubdomainIsNullAndCodeIgnoreCaseAndActiveTrue("riverdale"))
                .thenReturn(Optional.of(school));
        when(brandingRepository.findBySchool_Id(null)).thenReturn(Optional.empty());

        SchoolBrandingService.Branding result =
                new SchoolBrandingService(schools, brandingRepository, null).publicBranding("riverdale");

        assertEquals("Riverdale Academy", result.schoolName());
        assertEquals("RIVERDALE", result.schoolCode());
        assertEquals("riverdale", result.subdomain());
        assertNull(result.logoPath());
    }

    @Test
    void resolvesBrandingByConfiguredSubdomain() {
        SchoolRepository schools = mock(SchoolRepository.class);
        SchoolBrandingRepository brandingRepository = mock(SchoolBrandingRepository.class);
        School school = new School("Riverdale Academy", "RIVERDALE", "riverdale-east", "Hyderabad");
        when(schools.findBySubdomainIgnoreCaseAndActiveTrue("riverdale-east")).thenReturn(Optional.of(school));
        when(brandingRepository.findBySchool_Id(null)).thenReturn(Optional.empty());

        SchoolBrandingService.Branding result =
                new SchoolBrandingService(schools, brandingRepository, null).publicBranding("riverdale-east");

        assertEquals("riverdale-east", result.subdomain());
    }
}
