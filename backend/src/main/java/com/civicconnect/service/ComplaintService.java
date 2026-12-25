package com.civicconnect.service;

import com.civicconnect.dto.common.PageResponse;
import com.civicconnect.dto.complaint.CitizenStatsResponse;
import com.civicconnect.dto.complaint.ComplaintCreateRequest;
import com.civicconnect.dto.complaint.ComplaintDepartmentUpdateRequest;
import com.civicconnect.dto.complaint.ComplaintDetailResponse;
import com.civicconnect.dto.complaint.ComplaintStatsResponse;
import com.civicconnect.dto.complaint.ComplaintStatusUpdateRequest;
import com.civicconnect.dto.complaint.ComplaintSummaryResponse;
import com.civicconnect.entity.Complaint;
import com.civicconnect.entity.ComplaintCategory;
import com.civicconnect.entity.ComplaintImage;
import com.civicconnect.entity.ComplaintStatus;
import com.civicconnect.entity.ComplaintStatusHistory;
import com.civicconnect.entity.Department;
import com.civicconnect.entity.User;
import com.civicconnect.exception.BadRequestException;
import com.civicconnect.exception.ConflictException;
import com.civicconnect.exception.ResourceNotFoundException;
import com.civicconnect.repository.ComplaintRepository;
import com.civicconnect.repository.ComplaintStatusHistoryRepository;
import com.civicconnect.repository.DepartmentRepository;
import com.civicconnect.repository.UserRepository;
import com.civicconnect.security.UserPrincipal;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ComplaintService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final DateTimeFormatter TICKET_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String TICKET_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ComplaintRepository complaintRepository;
    private final ComplaintStatusHistoryRepository historyRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    public ComplaintService(
        ComplaintRepository complaintRepository,
        ComplaintStatusHistoryRepository historyRepository,
        DepartmentRepository departmentRepository,
        UserRepository userRepository,
        FileStorageService fileStorageService
    ) {
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public ComplaintDetailResponse createComplaint(
        ComplaintCreateRequest request,
        List<MultipartFile> images,
        UserPrincipal principal
    ) {
        User reporter = userRepository.findById(principal.getId())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Department department = departmentRepository.findBySlug(request.category().getDepartmentSlug())
            .orElseThrow(() -> new ResourceNotFoundException(
                "No department configured for category " + request.category().name()
            ));

        List<ComplaintImage> storedImages = fileStorageService.storeImages(images);
        try {
            Complaint complaint = new Complaint(
                generateUniqueTicketId(),
                request.title().trim(),
                normalizeOptional(request.description()),
                request.category(),
                request.latitude(),
                request.longitude(),
                normalizeOptional(request.address()),
                reporter,
                department
            );
            storedImages.forEach(complaint::addImage);

            Complaint saved = complaintRepository.save(complaint);
            ComplaintStatusHistory initialEntry = new ComplaintStatusHistory(
                saved,
                null,
                ComplaintStatus.SUBMITTED,
                "Complaint submitted",
                reporter
            );
            historyRepository.save(initialEntry);

            return ComplaintDetailResponse.from(saved, List.of(initialEntry));
        } catch (RuntimeException ex) {
            fileStorageService.deleteQuietly(storedImages.stream().map(ComplaintImage::getStoredFilename).toList());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ComplaintSummaryResponse> getMyComplaints(UserPrincipal principal, int page, int size) {
        Pageable pageable = buildPageable(page, size);
        Page<Complaint> result = complaintRepository.findByReporterId(principal.getId(), pageable);
        return PageResponse.from(result.map(ComplaintSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<ComplaintSummaryResponse> searchComplaints(
        ComplaintStatus status,
        ComplaintCategory category,
        Long departmentId,
        String search,
        int page,
        int size
    ) {
        Pageable pageable = buildPageable(page, size);
        Specification<Complaint> spec = (root, query, cb) -> {
            if (query != null && Complaint.class.equals(query.getResultType())) {
                root.fetch("department", JoinType.LEFT);
                root.fetch("reporter", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("ticketId")), pattern),
                    cb.like(cb.lower(cb.coalesce(root.get("address"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Complaint> result = complaintRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(ComplaintSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public ComplaintDetailResponse getComplaintById(Long id, UserPrincipal principal) {
        Complaint complaint = complaintRepository.findDetailedById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));

        if (!principal.isAdmin() && !complaint.getReporter().getId().equals(principal.getId())) {
            throw new ResourceNotFoundException("Complaint not found");
        }

        List<ComplaintStatusHistory> history = historyRepository.findByComplaintIdOrderByCreatedAtDescIdDesc(id);
        return ComplaintDetailResponse.from(complaint, history);
    }

    @Transactional
    public ComplaintDetailResponse updateStatus(
        Long id,
        ComplaintStatusUpdateRequest request,
        UserPrincipal principal
    ) {
        Complaint complaint = complaintRepository.findDetailedById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));

        ComplaintStatus currentStatus = complaint.getStatus();
        ComplaintStatus targetStatus = request.status();

        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new ConflictException(
                "Cannot transition complaint from " + currentStatus.name() + " to " + targetStatus.name()
            );
        }

        String note = normalizeOptional(request.note());
        if (targetStatus == ComplaintStatus.REJECTED && note == null) {
            throw new BadRequestException("A reason note is required when rejecting a complaint");
        }

        User actor = userRepository.findById(principal.getId())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        complaint.transitionTo(targetStatus);
        complaintRepository.save(complaint);

        ComplaintStatusHistory historyEntry = new ComplaintStatusHistory(
            complaint,
            currentStatus,
            targetStatus,
            note,
            actor
        );
        historyRepository.save(historyEntry);

        List<ComplaintStatusHistory> history = historyRepository.findByComplaintIdOrderByCreatedAtDescIdDesc(id);
        return ComplaintDetailResponse.from(complaint, history);
    }

    @Transactional(readOnly = true)
    public ComplaintStatsResponse getStats() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ComplaintStatus s : ComplaintStatus.values()) {
            byStatus.put(s.name(), 0L);
        }
        long total = 0;
        for (ComplaintRepository.StatusCountProjection row : complaintRepository.countByStatus()) {
            byStatus.put(row.getStatus().name(), row.getCount());
            total += row.getCount();
        }

        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (ComplaintCategory c : ComplaintCategory.values()) {
            byCategory.put(c.name(), 0L);
        }
        for (ComplaintRepository.CategoryCountProjection row : complaintRepository.countByCategory()) {
            byCategory.put(row.getCategory().name(), row.getCount());
        }

        List<ComplaintRepository.ResolutionTimeProjection> resolved =
            complaintRepository.findResolutionTimes(ComplaintStatus.RESOLVED);
        Double avgHours = null;
        if (!resolved.isEmpty()) {
            double totalMinutes = resolved.stream()
                .mapToLong(r -> Math.max(0L, Duration.between(r.getCreatedAt(), r.getResolvedAt()).toMinutes()))
                .average()
                .orElse(0.0);
            avgHours = Math.round((totalMinutes / 60.0) * 10.0) / 10.0;
        }

        return new ComplaintStatsResponse(total, byStatus, byCategory, avgHours);
    }

    @Transactional(readOnly = true)
    public CitizenStatsResponse getMyStats(UserPrincipal principal) {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ComplaintStatus s : ComplaintStatus.values()) {
            byStatus.put(s.name(), 0L);
        }
        long total = 0;
        for (ComplaintRepository.StatusCountProjection row : complaintRepository.countByStatusForReporter(principal.getId())) {
            byStatus.put(row.getStatus().name(), row.getCount());
            total += row.getCount();
        }
        long pending = byStatus.get(ComplaintStatus.SUBMITTED.name())
            + byStatus.get(ComplaintStatus.UNDER_REVIEW.name())
            + byStatus.get(ComplaintStatus.IN_PROGRESS.name());
        return new CitizenStatsResponse(
            total,
            pending,
            byStatus.get(ComplaintStatus.RESOLVED.name()),
            byStatus.get(ComplaintStatus.REJECTED.name()),
            byStatus
        );
    }

    @Transactional
    public ComplaintDetailResponse assignDepartment(
        Long id,
        ComplaintDepartmentUpdateRequest request,
        UserPrincipal principal
    ) {
        Complaint complaint = complaintRepository.findDetailedById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));

        Department nextDepartment = departmentRepository.findById(request.departmentId())
            .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        Department previousDepartment = complaint.getDepartment();
        if (previousDepartment.getId().equals(nextDepartment.getId())) {
            throw new BadRequestException("Complaint is already assigned to " + nextDepartment.getName());
        }

        User actor = userRepository.findById(principal.getId())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        complaint.assignDepartment(nextDepartment);
        complaintRepository.save(complaint);

        String extraNote = normalizeOptional(request.note());
        String auditNote = "Reassigned from " + previousDepartment.getName() + " to " + nextDepartment.getName()
            + (extraNote != null ? ": " + extraNote : "");

        ComplaintStatusHistory historyEntry = new ComplaintStatusHistory(
            complaint,
            complaint.getStatus(),
            complaint.getStatus(),
            auditNote,
            actor
        );
        historyRepository.save(historyEntry);

        List<ComplaintStatusHistory> history = historyRepository.findByComplaintIdOrderByCreatedAtDescIdDesc(id);
        return ComplaintDetailResponse.from(complaint, history);
    }

    private Pageable buildPageable(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    }

    private String generateUniqueTicketId() {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(TICKET_DATE_FORMAT);
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder suffix = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                suffix.append(TICKET_ALPHABET.charAt(RANDOM.nextInt(TICKET_ALPHABET.length())));
            }
            String candidate = "CC-" + datePart + "-" + suffix;
            if (!complaintRepository.existsByTicketId(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate unique ticket ID");
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
