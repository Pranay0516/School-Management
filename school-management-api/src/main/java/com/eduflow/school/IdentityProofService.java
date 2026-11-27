package com.eduflow.school;

import com.eduflow.auth.UserAccount;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class IdentityProofService {
    public static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final Pattern ID_NUMBER = Pattern.compile("[A-Za-z0-9]{4,32}");
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/png", ".png");

    private final IdentityProofRepository proofs;

    public IdentityProofService(IdentityProofRepository proofs) {
        this.proofs = proofs;
    }

    @Transactional
    public void save(UserAccount account, GovernmentIdType idType, String idNumber, MultipartFile proof) {
        if (idType == null) {
            throw new IllegalArgumentException("Select a government ID type.");
        }
        String normalizedNumber = idNumber == null
                ? ""
                : idNumber.replaceAll("[\\s-]", "").trim();
        if (!ID_NUMBER.matcher(normalizedNumber).matches()) {
            throw new IllegalArgumentException(
                    "Government ID must contain 4–32 letters or numbers. The complete number is not retained.");
        }
        if (proof == null || proof.isEmpty()) {
            throw new IllegalArgumentException("Upload proof of the selected government ID.");
        }
        if (proof.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Government ID proof must be 5 MB or smaller.");
        }
        String contentType = proof.getContentType() == null
                ? ""
                : proof.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.containsKey(contentType)) {
            throw new IllegalArgumentException("Government ID proof must be a PDF, JPEG, or PNG file.");
        }
        try {
            byte[] data = proof.getBytes();
            if (!matchesSignature(contentType, data)) {
                throw new IllegalArgumentException("The selected proof file does not match its file type.");
            }
            String originalName = proof.getOriginalFilename() == null
                    ? "identity-proof" + ALLOWED_TYPES.get(contentType)
                    : proof.getOriginalFilename().replace('\\', '/');
            String fileName = originalName.substring(originalName.lastIndexOf('/') + 1)
                    .replaceAll("[^A-Za-z0-9._-]", "_");
            if (fileName.isBlank()) fileName = "identity-proof" + ALLOWED_TYPES.get(contentType);
            if (fileName.length() > 180) fileName = fileName.substring(fileName.length() - 180);
            proofs.save(new IdentityProofRecord(account, idType,
                    normalizedNumber.substring(normalizedNumber.length() - 4),
                    fileName, contentType, data));
        } catch (IOException exception) {
            throw new IllegalArgumentException("The government ID proof could not be read.", exception);
        }
    }

    @Transactional(readOnly = true)
    public IdentityMetadata metadata(Long schoolId, String customId) {
        IdentityProofRecord record = find(schoolId, customId);
        return new IdentityMetadata(record.getIdType(), record.getIdLastFour());
    }

    @Transactional(readOnly = true)
    public Map<String, IdentityMetadata> metadataForSchool(Long schoolId) {
        return proofs.findAllByAccount_School_Id(schoolId).stream()
                .collect(Collectors.toMap(
                        record -> record.getAccount().getCustomId(),
                        record -> new IdentityMetadata(record.getIdType(), record.getIdLastFour())));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> download(Long schoolId, String customId) {
        IdentityProofRecord record = find(schoolId, customId);
        MediaType mediaType = MediaType.parseMediaType(record.getProofContentType());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + record.getProofFileName() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(record.getProofData());
    }

    private IdentityProofRecord find(Long schoolId, String customId) {
        return proofs.findByAccount_School_IdAndAccount_CustomId(schoolId, customId)
                .orElseThrow(() -> new EntityNotFoundException("Government ID proof not found."));
    }

    private static boolean matchesSignature(String contentType, byte[] data) {
        if (contentType.equals("application/pdf")) {
            return data.length >= 5 && data[0] == '%'
                    && data[1] == 'P' && data[2] == 'D' && data[3] == 'F' && data[4] == '-';
        }
        if (contentType.equals("image/png")) {
            return data.length >= 8 && (data[0] & 0xff) == 0x89
                    && data[1] == 'P' && data[2] == 'N' && data[3] == 'G';
        }
        return data.length >= 3 && (data[0] & 0xff) == 0xff
                && (data[1] & 0xff) == 0xd8 && (data[2] & 0xff) == 0xff;
    }

    public record IdentityMetadata(GovernmentIdType idType, String lastFour) {
        public String maskedId() {
            return idType.name().replace('_', ' ') + " •••• " + lastFour;
        }
    }
}
