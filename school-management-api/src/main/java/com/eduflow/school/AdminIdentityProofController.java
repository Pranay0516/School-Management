package com.eduflow.school;

import com.eduflow.tenant.TenantContext;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/members")
@PreAuthorize("hasRole('ADMIN')")
public class AdminIdentityProofController {
    private final IdentityProofService proofs;

    public AdminIdentityProofController(IdentityProofService proofs) {
        this.proofs = proofs;
    }

    @GetMapping("/{customId}/identity-proof")
    public ResponseEntity<byte[]> download(@PathVariable String customId) {
        return proofs.download(TenantContext.requireSchoolId(), customId);
    }
}
