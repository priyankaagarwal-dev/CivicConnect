package com.civicconnect.dto.auth;

import com.civicconnect.dto.department.DepartmentResponse;
import com.civicconnect.entity.Role;
import com.civicconnect.entity.User;
import java.time.Instant;

public record UserResponse(
    Long id,
    String name,
    String email,
    Role role,
    DepartmentResponse department,
    Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole(),
            user.getDepartment() != null ? DepartmentResponse.from(user.getDepartment()) : null,
            user.getCreatedAt()
        );
    }
}
