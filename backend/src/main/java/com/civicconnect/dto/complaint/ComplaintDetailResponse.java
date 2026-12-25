package com.civicconnect.dto.complaint;

import com.civicconnect.dto.department.DepartmentResponse;
import com.civicconnect.entity.Complaint;
import com.civicconnect.entity.ComplaintCategory;
import com.civicconnect.entity.ComplaintStatus;
import com.civicconnect.entity.ComplaintStatusHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ComplaintDetailResponse(
    Long id,
    String ticketId,
    String title,
    String description,
    ComplaintCategory category,
    ComplaintStatus status,
    BigDecimal latitude,
    BigDecimal longitude,
    String address,
    Long reporterId,
    String reporterName,
    DepartmentResponse department,
    List<ComplaintAttachmentResponse> images,
    List<ComplaintStatusHistoryResponse> statusHistory,
    Instant resolvedAt,
    Instant createdAt,
    Instant updatedAt
) {
    public static ComplaintDetailResponse from(Complaint complaint, List<ComplaintStatusHistory> history) {
        return new ComplaintDetailResponse(
            complaint.getId(),
            complaint.getTicketId(),
            complaint.getTitle(),
            complaint.getDescription(),
            complaint.getCategory(),
            complaint.getStatus(),
            complaint.getLatitude(),
            complaint.getLongitude(),
            complaint.getAddress(),
            complaint.getReporter().getId(),
            complaint.getReporter().getName(),
            DepartmentResponse.from(complaint.getDepartment()),
            complaint.getImages().stream().map(ComplaintAttachmentResponse::from).toList(),
            history.stream().map(ComplaintStatusHistoryResponse::from).toList(),
            complaint.getResolvedAt(),
            complaint.getCreatedAt(),
            complaint.getUpdatedAt()
        );
    }
}
