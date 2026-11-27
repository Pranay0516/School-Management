CREATE TABLE school_departments (
    id BIGSERIAL PRIMARY KEY,
    school_id BIGINT NOT NULL REFERENCES schools (id),
    name VARCHAR(120) NOT NULL,
    description VARCHAR(1000),
    CONSTRAINT uk_school_department_name UNIQUE (school_id, name)
);

INSERT INTO school_departments (school_id, name)
SELECT school_id, MIN(department)
FROM teachers
WHERE school_id IS NOT NULL AND department IS NOT NULL AND BTRIM(department) <> ''
GROUP BY school_id, LOWER(BTRIM(department));
