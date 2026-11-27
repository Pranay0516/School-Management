package com.eduflow.school;

import com.eduflow.tenant.SchoolScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "school_departments", uniqueConstraints = {
        @UniqueConstraint(name = "uk_school_department_name", columnNames = {"school_id", "name"})
})
@Filter(name = "schoolScope", condition = "school_id = :schoolId")
public class SchoolDepartment extends SchoolScopedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 1000)
    private String description;

    protected SchoolDepartment() {}

    public SchoolDepartment(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }

    public void update(String name, String description) {
        this.name = name;
        this.description = description;
    }
}
