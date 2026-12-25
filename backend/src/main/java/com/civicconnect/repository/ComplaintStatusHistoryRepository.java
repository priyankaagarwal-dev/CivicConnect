package com.civicconnect.repository;

import com.civicconnect.entity.ComplaintStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintStatusHistoryRepository extends JpaRepository<ComplaintStatusHistory, Long> {

    @EntityGraph(attributePaths = "changedBy")
    List<ComplaintStatusHistory> findByComplaintIdOrderByCreatedAtDescIdDesc(Long complaintId);
}
