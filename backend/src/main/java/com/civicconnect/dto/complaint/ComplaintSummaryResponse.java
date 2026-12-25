package com.civicconnect.dto.complaint;

import com.civicconnect.dto.department.DepartmentResponse;
import com.civicconnect.entity.Complaint;
import com.civicconnect.entity.ComplaintCategory;
import com.civicconnect.entity.ComplaintStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record ComplaintSummaryResponse(
    Long id,
    String ticketId,
    String title,
    ComplaintCategory category,
    ComplaintStatus status,
    BigDecimal latitude,
    BigDecimal longitude,
    String address,
    String reporterName,
    DepartmentResponse department,
    Instant resolvedAt,
    Instant createdAt,
    Instant updatedAt
) {
    public static ComplaintSummaryResponse from(Complaint complaint) {
        return new ComplaintSummaryResponse(
            complaint.getId(),
            complaint.getTicketId(),
            complaint.getTitle(),
            complaint.getCategory(),
            complaint.getStatus(),
            complaint.getLatitude(),
            complaint.getLongitude(),
            complaint.getAddress(),
            complaint.getReporter().getName(),
            DepartmentResponse.from(complaint.getDepartment()),
            complaint.getResolvedAt(),
            complaint.getCreatedAt(),
            complaint.getUpdatedAt()
        );
    }
}
