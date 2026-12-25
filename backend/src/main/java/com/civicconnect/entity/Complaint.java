package com.civicconnect.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(
    name = "complaints",
    indexes = {
        @Index(name = "idx_complaints_reporter_created", columnList = "reporter_id, created_at"),
        @Index(name = "idx_complaints_status_category", columnList = "status, category"),
        @Index(name = "idx_complaints_department_status", columnList = "department_id, status"),
        @Index(name = "idx_complaints_created_at", columnList = "created_at")
    }
)
public class Complaint extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_id", nullable = false, unique = true, length = 32)
    private String ticketId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ComplaintCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ComplaintStatus status;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(length = 255)
    private String address;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "complaint_images", joinColumns = @JoinColumn(name = "complaint_id"))
    @OrderColumn(name = "sort_order")
    private List<ComplaintImage> images = new ArrayList<>();

    protected Complaint() {
    }

    public Complaint(
        String ticketId,
        String title,
        String description,
        ComplaintCategory category,
        BigDecimal latitude,
        BigDecimal longitude,
        String address,
        User reporter,
        Department department
    ) {
        this.ticketId = ticketId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.status = ComplaintStatus.SUBMITTED;
        this.latitude = latitude;
        this.longitude = longitude;
        this.address = address;
        this.reporter = reporter;
        this.department = department;
    }

    public void addImage(ComplaintImage image) {
        this.images.add(image);
    }

    public void transitionTo(ComplaintStatus targetStatus) {
        this.status = targetStatus;
        if (targetStatus == ComplaintStatus.RESOLVED) {
            this.resolvedAt = Instant.now();
        }
    }

    public void assignDepartment(Department newDepartment) {
        this.department = newDepartment;
    }

    public Long getId() {
        return id;
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ComplaintCategory getCategory() {
        return category;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public String getAddress() {
        return address;
    }

    public User getReporter() {
        return reporter;
    }

    public Department getDepartment() {
        return department;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public List<ComplaintImage> getImages() {
        return Collections.unmodifiableList(images);
    }
}
