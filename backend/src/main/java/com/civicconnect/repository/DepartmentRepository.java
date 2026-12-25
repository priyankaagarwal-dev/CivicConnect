package com.civicconnect.repository;

import com.civicconnect.entity.Department;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findBySlug(String slug);

    List<Department> findAllByOrderByNameAsc();
}
