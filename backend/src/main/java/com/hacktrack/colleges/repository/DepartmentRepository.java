package com.hacktrack.colleges.repository;

import com.hacktrack.colleges.entity.Department;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {
    java.util.List<Department> findByCollegeIdOrderByName(UUID collegeId);

    Optional<Department> findByCollegeIdAndNameIgnoreCase(UUID collegeId, String name);

    Page<Department> findByCollegeId(UUID collegeId, Pageable pageable);

    Optional<Department> findByIdAndCollegeId(UUID id, UUID collegeId);
}
