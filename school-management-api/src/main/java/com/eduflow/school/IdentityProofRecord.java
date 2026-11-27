package com.eduflow.school;

import com.eduflow.auth.UserAccount;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "member_identity_proofs", uniqueConstraints = {
        @UniqueConstraint(name = "uk_member_identity_proof_account", columnNames = "account_id")
})
public class IdentityProofRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_member_identity_proof_account"))
    private UserAccount account;

    @Enumerated(EnumType.STRING)
    @Column(name = "id_type", nullable = false, length = 24)
    private GovernmentIdType idType;

    @Column(name = "id_last_four", nullable = false, length = 4)
    private String idLastFour;

    @Column(name = "proof_file_name", nullable = false, length = 180)
    private String proofFileName;

    @Column(name = "proof_content_type", nullable = false, length = 40)
    private String proofContentType;

    @JdbcTypeCode(SqlTypes.LONGVARBINARY)
    @Column(name = "proof_data", nullable = false)
    private byte[] proofData;

    protected IdentityProofRecord() {}

    public IdentityProofRecord(
            UserAccount account, GovernmentIdType idType, String idLastFour,
            String proofFileName, String proofContentType, byte[] proofData) {
        this.account = account;
        this.idType = idType;
        this.idLastFour = idLastFour;
        this.proofFileName = proofFileName;
        this.proofContentType = proofContentType;
        this.proofData = proofData.clone();
    }

    public Long getId() { return id; }
    public UserAccount getAccount() { return account; }
    public GovernmentIdType getIdType() { return idType; }
    public String getIdLastFour() { return idLastFour; }
    public String getProofFileName() { return proofFileName; }
    public String getProofContentType() { return proofContentType; }
    public byte[] getProofData() { return proofData.clone(); }
}
