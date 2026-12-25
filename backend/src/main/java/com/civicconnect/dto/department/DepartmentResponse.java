package com.civicconnect.dto.department;

import com.civicconnect.entity.Department;

public record DepartmentResponse(
    Long id,
    String name,
    String slug,
    String description
) {
    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(
            department.getId(),
            department.getName(),
            department.getSlug(),
            department.getDescription()
        );
    }
}
