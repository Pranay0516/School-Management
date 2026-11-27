ALTER TABLE schools ADD COLUMN subdomain VARCHAR(32);

UPDATE schools
SET subdomain = LOWER(code)
WHERE subdomain IS NULL;

ALTER TABLE schools
    MODIFY COLUMN subdomain VARCHAR(32) NOT NULL,
    ADD CONSTRAINT uk_school_subdomain UNIQUE (subdomain);
