package com.eduflow.school;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "school_branding", uniqueConstraints = {
        @UniqueConstraint(name = "uk_school_branding_school", columnNames = "school_id")
})
public class SchoolBrandingRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_school_branding_school"))
    private School school;

    @Lob
    @Column(name = "logo_data")
    private byte[] logoData;

    @Column(name = "logo_content_type", length = 50)
    private String logoContentType;

    protected SchoolBrandingRecord() {}

    public SchoolBrandingRecord(School school, byte[] logoData, String logoContentType) {
        this.school = school;
        this.logoData = logoData == null ? null : logoData.clone();
        this.logoContentType = logoContentType;
    }

    public byte[] getLogoData() { return logoData == null ? null : logoData.clone(); }
    public String getLogoContentType() { return logoContentType; }

    public void setLogo(byte[] logoData, String logoContentType) {
        this.logoData = logoData == null ? null : logoData.clone();
        this.logoContentType = logoContentType;
    }
}
