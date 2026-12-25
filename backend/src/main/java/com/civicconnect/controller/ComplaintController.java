package com.civicconnect.controller;

import com.civicconnect.dto.common.PageResponse;
import com.civicconnect.dto.complaint.CitizenStatsResponse;
import com.civicconnect.dto.complaint.ComplaintCreateRequest;
import com.civicconnect.dto.complaint.ComplaintDepartmentUpdateRequest;
import com.civicconnect.dto.complaint.ComplaintDetailResponse;
import com.civicconnect.dto.complaint.ComplaintStatsResponse;
import com.civicconnect.dto.complaint.ComplaintStatusUpdateRequest;
import com.civicconnect.dto.complaint.ComplaintSummaryResponse;
import com.civicconnect.entity.ComplaintCategory;
import com.civicconnect.entity.ComplaintStatus;
import com.civicconnect.security.UserPrincipal;
import com.civicconnect.service.ComplaintService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<ComplaintDetailResponse> createComplaint(
        @Valid @ModelAttribute ComplaintCreateRequest request,
        @RequestPart(value = "images", required = false) List<MultipartFile> images,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        ComplaintDetailResponse created = complaintService.createComplaint(request, images, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<PageResponse<ComplaintSummaryResponse>> getMyComplaints(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(complaintService.getMyComplaints(principal, page, size));
    }

    @GetMapping("/mine/stats")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<CitizenStatsResponse> getMyStats(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(complaintService.getMyStats(principal));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ComplaintStatsResponse> getStats() {
        return ResponseEntity.ok(complaintService.getStats());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<ComplaintSummaryResponse>> listComplaints(
        @RequestParam(required = false) ComplaintStatus status,
        @RequestParam(required = false) ComplaintCategory category,
        @RequestParam(required = false) Long departmentId,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
            complaintService.searchComplaints(status, category, departmentId, search, page, size)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CITIZEN', 'ADMIN')")
    public ResponseEntity<ComplaintDetailResponse> getComplaint(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(complaintService.getComplaintById(id, principal));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ComplaintDetailResponse> updateStatus(
        @PathVariable Long id,
        @Valid @RequestBody ComplaintStatusUpdateRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(complaintService.updateStatus(id, request, principal));
    }

    @PatchMapping("/{id}/department")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ComplaintDetailResponse> assignDepartment(
        @PathVariable Long id,
        @Valid @RequestBody ComplaintDepartmentUpdateRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(complaintService.assignDepartment(id, request, principal));
    }
}
