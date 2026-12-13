package com.hacktrack.users.repository;

import com.hacktrack.common.enums.VerificationStatus;
import com.hacktrack.users.entity.Student;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, UUID> {
    // Serialize profile edits with a representative's verification decision.
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Student> findForUpdateByUserId(UUID userId);

    Optional<Student> findByUserId(UUID userId);

    boolean existsByDepartmentId(UUID departmentId);

    Page<Student> findByCollegeIdAndVerificationStatus(UUID collegeId, VerificationStatus status, Pageable pageable);
}
