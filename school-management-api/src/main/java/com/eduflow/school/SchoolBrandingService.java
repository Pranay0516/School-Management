package com.eduflow.school;

import com.eduflow.dashboard.SchoolProfileRepository;
import com.eduflow.tenant.TenantContext;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;

@Service
public class SchoolBrandingService {
    private static final long MAX_LOGO_BYTES = 1_048_576;
    private static final int MAX_LOGO_DIMENSION = 2048;

    private final SchoolRepository schools;
    private final SchoolBrandingRepository schoolBranding;
    private final SchoolProfileRepository profiles;

    public SchoolBrandingService(
            SchoolRepository schools,
            SchoolBrandingRepository schoolBranding,
            SchoolProfileRepository profiles) {
        this.schools = schools;
        this.schoolBranding = schoolBranding;
        this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public Branding publicBranding(String subdomain) {
        School school = findActiveSchool(subdomain);
        return toBranding(school);
    }

    @Transactional(readOnly = true)
    public Logo publicLogo(String subdomain) {
        School school = findActiveSchool(subdomain);
        SchoolBrandingRecord record = schoolBranding.findBySchool_Id(school.getId())
                .orElseThrow(() -> new EntityNotFoundException("This school has not uploaded a logo."));
        byte[] image = record.getLogoData();
        if (image == null || record.getLogoContentType() == null) {
            throw new EntityNotFoundException("This school has not uploaded a logo.");
        }
        return new Logo(image, record.getLogoContentType());
    }

    @Transactional(readOnly = true)
    public Branding currentSchoolBranding() {
        School school = schools.findById(TenantContext.requireSchoolId())
                .orElseThrow(() -> new EntityNotFoundException("School not found."));
        return toBranding(school);
    }

    @Transactional
    public Branding updateSchoolBranding(
            String schoolName, MultipartFile logo, boolean removeLogo) {
        if (schoolName == null || schoolName.isBlank() || schoolName.trim().length() > 120) {
            throw new IllegalArgumentException("School name is required and must be 120 characters or fewer.");
        }
        if (removeLogo && logo != null && !logo.isEmpty()) {
            throw new IllegalArgumentException("Choose a new logo or remove the current logo, not both.");
        }

        School school = schools.findById(TenantContext.requireSchoolId())
                .orElseThrow(() -> new EntityNotFoundException("School not found."));

        school.setName(schoolName.trim());
        SchoolBrandingRecord record = schoolBranding.findBySchool_Id(school.getId()).orElse(null);
        if (removeLogo) {
            if (record != null) record.setLogo(null, null);
        } else if (logo != null && !logo.isEmpty()) {
            LogoAsset asset = validateLogo(logo);
            if (record == null) {
                schoolBranding.save(new SchoolBrandingRecord(
                        school, asset.data(), asset.contentType()));
            } else {
                record.setLogo(asset.data(), asset.contentType());
            }
        }
        profiles.findFirstByOrderByIdAsc()
                .ifPresent(profile -> profile.schoolName = schoolName.trim());
        return toBranding(school);
    }

    @Transactional
    public void addLogoToSchool(School school, MultipartFile upload) {
        if (upload == null || upload.isEmpty()) return;
        LogoAsset asset = validateLogo(upload);
        schoolBranding.save(new SchoolBrandingRecord(school, asset.data(), asset.contentType()));
    }

    private School findActiveSchool(String subdomain) {
        if (subdomain == null || !subdomain.matches("(?i)[a-z0-9](?:[a-z0-9-]{0,30}[a-z0-9])")) {
            throw new EntityNotFoundException("School not found.");
        }
        return schools.findBySubdomainIgnoreCaseAndActiveTrue(subdomain)
                .or(() -> schools.findBySubdomainIsNullAndCodeIgnoreCaseAndActiveTrue(subdomain))
                .orElseThrow(() -> new EntityNotFoundException("School not found."));
    }

    private Branding toBranding(School school) {
        boolean hasLogo = schoolBranding.findBySchool_Id(school.getId())
                .map(record -> record.getLogoData() != null)
                .orElse(false);
        String logoPath = !hasLogo ? null
                : "/v1/public/branding/" + school.getSubdomain() + "/logo";
        return new Branding(school.getName(), school.getCode(), school.getSubdomain(), logoPath);
    }

    private LogoAsset validateLogo(MultipartFile upload) {
        if (upload.getSize() > MAX_LOGO_BYTES) {
            throw new IllegalArgumentException("Logo must be 1 MB or smaller.");
        }

        try {
            byte[] data = upload.getBytes();
            String contentType = detectContentType(data);
            try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
                if (input == null) throw new IllegalArgumentException("The selected logo is not a valid image.");
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) throw new IllegalArgumentException("The selected logo is not a valid image.");
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (width < 1 || height < 1
                            || width > MAX_LOGO_DIMENSION || height > MAX_LOGO_DIMENSION) {
                        throw new IllegalArgumentException("Logo dimensions must not exceed 2048 by 2048 pixels.");
                    }
                    reader.read(0);
                } finally {
                    reader.dispose();
                }
            }
            return new LogoAsset(data, contentType);
        } catch (IOException exception) {
            throw new IllegalArgumentException("The selected logo could not be read as a valid image.", exception);
        }
    }

    private String detectContentType(byte[] data) {
        if (data.length >= 8
                && data[0] == (byte) 0x89 && data[1] == 0x50 && data[2] == 0x4e
                && data[3] == 0x47 && data[4] == 0x0d && data[5] == 0x0a
                && data[6] == 0x1a && data[7] == 0x0a) {
            return "image/png";
        }
        if (data.length >= 3 && data[0] == (byte) 0xff && data[1] == (byte) 0xd8
                && data[2] == (byte) 0xff) {
            return "image/jpeg";
        }
        throw new IllegalArgumentException("Logo must be a PNG or JPEG image.");
    }

    public record Branding(String schoolName, String schoolCode, String subdomain, String logoPath) {}
    public record Logo(byte[] data, String contentType) {}
    private record LogoAsset(byte[] data, String contentType) {}
}
