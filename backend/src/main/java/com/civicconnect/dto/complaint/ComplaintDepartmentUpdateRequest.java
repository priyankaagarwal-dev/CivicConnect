package com.civicconnect.dto.complaint;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ComplaintDepartmentUpdateRequest(
    @NotNull(message = "Choose a department")
    Long departmentId,

    @Size(max = 500, message = "Note must not exceed 500 characters")
    String note
) {
}
