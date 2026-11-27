CREATE TABLE school_branding (
    id BIGINT NOT NULL AUTO_INCREMENT,
    school_id BIGINT NOT NULL,
    logo_data LONGBLOB,
    logo_content_type VARCHAR(50),
    CONSTRAINT pk_school_branding PRIMARY KEY (id),
    CONSTRAINT uk_school_branding_school UNIQUE (school_id),
    CONSTRAINT fk_school_branding_school FOREIGN KEY (school_id) REFERENCES schools (id)
);
