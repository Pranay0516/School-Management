package com.eduflow.school;

import com.eduflow.auth.UserAccount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class IdentityProofServiceTest {
    @Mock
    private IdentityProofRepository proofs;

    @Mock
    private UserAccount account;

    @Test
    void storesOnlyTheLastFourIdCharactersAndTheValidatedProof() {
        IdentityProofService service = new IdentityProofService(proofs);
        byte[] pdf = "%PDF-1.4 test".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile(
                "identityProof", "proof.pdf", "application/pdf", pdf);

        service.save(account, GovernmentIdType.PAN, "ABCD1234567", file);

        ArgumentCaptor<IdentityProofRecord> record = ArgumentCaptor.forClass(IdentityProofRecord.class);
        verify(proofs).save(record.capture());
        assertEquals("4567", record.getValue().getIdLastFour());
        assertArrayEquals(pdf, record.getValue().getProofData());
    }

    @Test
    void rejectsAFileWithAnInvalidSignature() {
        IdentityProofService service = new IdentityProofService(proofs);
        MockMultipartFile file = new MockMultipartFile(
                "identityProof", "proof.pdf", "application/pdf", "not a PDF".getBytes());

        assertThrows(IllegalArgumentException.class,
                () -> service.save(account, GovernmentIdType.PAN, "ABCD1234567", file));
    }
}
