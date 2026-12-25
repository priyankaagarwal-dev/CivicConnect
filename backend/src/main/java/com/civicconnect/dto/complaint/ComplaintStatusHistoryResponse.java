package com.civicconnect.dto.complaint;

import com.civicconnect.entity.ComplaintStatus;
import com.civicconnect.entity.ComplaintStatusHistory;
import com.civicconnect.entity.Role;
import java.time.Instant;

public record ComplaintStatusHistoryResponse(
    Long id,
    ComplaintStatus fromStatus,
    ComplaintStatus toStatus,
    String note,
    Long changedById,
    String changedByName,
    Role changedByRole,
    Instant createdAt
) {
    public static ComplaintStatusHistoryResponse from(ComplaintStatusHistory history) {
        return new ComplaintStatusHistoryResponse(
            history.getId(),
            history.getFromStatus(),
            history.getToStatus(),
            history.getNote(),
            history.getChangedBy().getId(),
            history.getChangedBy().getName(),
            history.getChangedBy().getRole(),
            history.getCreatedAt()
        );
    }
}
