CREATE TABLE school_departments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    school_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(1000),
    CONSTRAINT pk_school_departments PRIMARY KEY (id),
    CONSTRAINT uk_school_department_name UNIQUE (school_id, name),
    CONSTRAINT fk_school_department_school FOREIGN KEY (school_id) REFERENCES schools (id)
);

INSERT INTO school_departments (school_id, name)
SELECT school_id, MIN(department)
FROM teachers
WHERE school_id IS NOT NULL AND department IS NOT NULL AND TRIM(department) <> ''
GROUP BY school_id, LOWER(TRIM(department));
