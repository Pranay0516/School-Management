CREATE TABLE schools (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    code VARCHAR(12) NOT NULL,
    subdomain VARCHAR(32) NOT NULL,
    city VARCHAR(120),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_schools PRIMARY KEY (id),
    CONSTRAINT uk_school_code UNIQUE (code),
    CONSTRAINT uk_school_subdomain UNIQUE (subdomain)
);

CREATE TABLE school_branding (
    id BIGINT NOT NULL AUTO_INCREMENT,
    school_id BIGINT NOT NULL,
    logo_data LONGBLOB,
    logo_content_type VARCHAR(50),
    CONSTRAINT pk_school_branding PRIMARY KEY (id),
    CONSTRAINT uk_school_branding_school UNIQUE (school_id),
    CONSTRAINT fk_school_branding_school FOREIGN KEY (school_id) REFERENCES schools (id)
);

CREATE TABLE school_id_sequences (
    id BIGINT NOT NULL AUTO_INCREMENT,
    school_id BIGINT NOT NULL,
    role VARCHAR(16) NOT NULL,
    next_value BIGINT NOT NULL,
    CONSTRAINT pk_school_id_sequences PRIMARY KEY (id),
    CONSTRAINT uk_school_sequence_role UNIQUE (school_id, role),
    CONSTRAINT ck_school_sequence_role CHECK (role IN ('ADMIN', 'TEACHER', 'STUDENT')),
    CONSTRAINT ck_school_sequence_next_value CHECK (next_value > 0),
    CONSTRAINT fk_school_sequence_school FOREIGN KEY (school_id) REFERENCES schools (id)
);

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(191) NOT NULL,
    custom_id VARCHAR(32) NOT NULL,
    email VARCHAR(191),
    phone VARCHAR(32),
    display_name VARCHAR(120),
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    teacher_id BIGINT,
    student_id BIGINT,
    school_id BIGINT,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_custom_id UNIQUE (custom_id),
    CONSTRAINT uk_users_teacher UNIQUE (teacher_id),
    CONSTRAINT uk_users_student UNIQUE (student_id),
    CONSTRAINT ck_users_role CHECK (role IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER', 'STUDENT')),
    CONSTRAINT ck_users_school_role CHECK (
        (role = 'SUPER_ADMIN' AND school_id IS NULL)
        OR (role IN ('ADMIN', 'TEACHER', 'STUDENT') AND school_id IS NOT NULL)
    ),
    CONSTRAINT ck_users_profile_role CHECK (
        (role = 'TEACHER' AND teacher_id IS NOT NULL AND student_id IS NULL)
        OR (role = 'STUDENT' AND student_id IS NOT NULL AND teacher_id IS NULL)
        OR (role IN ('SUPER_ADMIN', 'ADMIN') AND teacher_id IS NULL AND student_id IS NULL)
    ),
    CONSTRAINT fk_users_school FOREIGN KEY (school_id) REFERENCES schools (id)
);

CREATE INDEX idx_user_school_role ON users (school_id, role);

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

CREATE TABLE school_subscriptions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    school_id BIGINT NOT NULL,
    plan_code VARCHAR(16) NOT NULL,
    student_count INT NOT NULL,
    monthly_price_per_student DECIMAL(10, 2),
    status VARCHAR(16) NOT NULL,
    feature_overrides_configured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_school_subscriptions PRIMARY KEY (id),
    CONSTRAINT uk_school_subscription_school UNIQUE (school_id),
    CONSTRAINT ck_school_subscription_plan
        CHECK (plan_code IN ('BASIC', 'STANDARD', 'PREMIUM', 'CUSTOM')),
    CONSTRAINT ck_school_subscription_students CHECK (student_count BETWEEN 100 AND 1000000),
    CONSTRAINT ck_school_subscription_status
        CHECK (status IN ('PENDING', 'ACTIVE', 'CANCELLED')),
    CONSTRAINT ck_school_subscription_price CHECK (
        (plan_code = 'CUSTOM' AND monthly_price_per_student IS NULL)
        OR (plan_code <> 'CUSTOM' AND monthly_price_per_student > 0)
    ),
    CONSTRAINT fk_school_subscription_school FOREIGN KEY (school_id) REFERENCES schools (id)
);

CREATE TABLE school_subscription_feature_overrides (
   subscription_id BIGINT NOT NULL,
   feature_code VARCHAR(40) NOT NULL,
   CONSTRAINT pk_school_subscription_feature_overrides PRIMARY KEY (subscription_id, feature_code),
   CONSTRAINT fk_subscription_feature_overrides_subscription
       FOREIGN KEY (subscription_id) REFERENCES school_subscriptions (id)
);

CREATE TABLE custom_plan_enquiries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    contact_name VARCHAR(120) NOT NULL,
    email VARCHAR(191) NOT NULL,
    institution_name VARCHAR(150) NOT NULL,
    student_count INT NOT NULL,
    requirements VARCHAR(2000),
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_custom_plan_enquiries PRIMARY KEY (id),
    CONSTRAINT ck_custom_plan_enquiry_students CHECK (student_count BETWEEN 100 AND 1000000),
    CONSTRAINT ck_custom_plan_enquiry_status
        CHECK (status IN ('NEW', 'CONTACTED', 'CLOSED'))
);

CREATE INDEX idx_custom_plan_enquiry_status_created
    ON custom_plan_enquiries (status, created_at);
