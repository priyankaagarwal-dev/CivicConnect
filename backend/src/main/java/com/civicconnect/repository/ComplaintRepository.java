package com.civicconnect.repository;

import com.civicconnect.entity.Complaint;
import com.civicconnect.entity.ComplaintCategory;
import com.civicconnect.entity.ComplaintStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, Long>, JpaSpecificationExecutor<Complaint> {

    @EntityGraph(attributePaths = {"reporter", "department", "images"})
    Optional<Complaint> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"department", "reporter"})
    Page<Complaint> findByReporterId(Long reporterId, Pageable pageable);

    boolean existsByTicketId(String ticketId);

    @Query("SELECT c.status AS status, COUNT(c) AS count FROM Complaint c GROUP BY c.status")
    List<StatusCountProjection> countByStatus();

    @Query("SELECT c.status AS status, COUNT(c) AS count FROM Complaint c WHERE c.reporter.id = :reporterId GROUP BY c.status")
    List<StatusCountProjection> countByStatusForReporter(@Param("reporterId") Long reporterId);

    @Query("SELECT c.category AS category, COUNT(c) AS count FROM Complaint c GROUP BY c.category")
    List<CategoryCountProjection> countByCategory();

    @Query("SELECT c.createdAt AS createdAt, c.resolvedAt AS resolvedAt FROM Complaint c " +
           "WHERE c.status = :status AND c.resolvedAt IS NOT NULL")
    List<ResolutionTimeProjection> findResolutionTimes(@Param("status") ComplaintStatus status);

    @Query("SELECT i.contentType FROM Complaint c JOIN c.images i WHERE i.storedFilename = :filename")
    Optional<String> findImageContentTypeByStoredFilename(@Param("filename") String filename);

    interface StatusCountProjection {
        ComplaintStatus getStatus();
        long getCount();
    }

    interface CategoryCountProjection {
        ComplaintCategory getCategory();
        long getCount();
    }

    interface ResolutionTimeProjection {
        Instant getCreatedAt();
        Instant getResolvedAt();
    }
}
