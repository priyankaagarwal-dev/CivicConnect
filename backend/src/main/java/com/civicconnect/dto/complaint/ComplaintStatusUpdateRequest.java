package com.civicconnect.dto.complaint;

import com.civicconnect.entity.ComplaintStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ComplaintStatusUpdateRequest(
    @NotNull(message = "Target status is required")
    ComplaintStatus status,

    @Size(max = 500, message = "Note must not exceed 500 characters")
    String note
) {
}
