ALTER TABLE users ADD COLUMN phone VARCHAR(32);
ALTER TABLE students
    ADD COLUMN parent_relationship VARCHAR(80),
    ADD COLUMN address VARCHAR(500),
    ADD COLUMN gender VARCHAR(16);
ALTER TABLE teachers
    ADD COLUMN qualification VARCHAR(160),
    ADD COLUMN joining_date DATE,
    ADD COLUMN address VARCHAR(500);

CREATE TABLE member_identity_proofs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    account_id BIGINT NOT NULL,
    id_type VARCHAR(24) NOT NULL,
    id_last_four VARCHAR(4) NOT NULL,
    proof_file_name VARCHAR(180) NOT NULL,
    proof_content_type VARCHAR(40) NOT NULL,
    proof_data LONGBLOB NOT NULL,
    CONSTRAINT pk_member_identity_proofs PRIMARY KEY (id),
    CONSTRAINT uk_member_identity_proof_account UNIQUE (account_id),
    CONSTRAINT ck_member_identity_proof_type CHECK (
        id_type IN ('AADHAAR', 'PAN', 'PASSPORT', 'VOTER_ID', 'DRIVING_LICENCE', 'OTHER')
    ),
    CONSTRAINT ck_member_identity_proof_content_type CHECK (
        proof_content_type IN ('application/pdf', 'image/jpeg', 'image/png')
    ),
    CONSTRAINT fk_member_identity_proof_account FOREIGN KEY (account_id) REFERENCES users (id)
);
