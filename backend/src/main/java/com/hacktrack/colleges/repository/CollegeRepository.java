package com.hacktrack.colleges.repository;

import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.colleges.entity.College;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollegeRepository extends JpaRepository<College, UUID> {
    boolean existsByNameIgnoreCase(String name);

    Page<College> findByVerificationStatus(VerificationStatus status, Pageable pageable);
}
