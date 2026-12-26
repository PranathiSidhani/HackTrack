
package com.hacktrack.organizers.repository;

import com.hacktrack.organizers.entity.OrganizerApplication;
import com.hacktrack.organizers.entity.OrganizerApplication.Status;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizerApplicationRepository
        extends JpaRepository<OrganizerApplication, UUID> {

    Optional<OrganizerApplication> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    List<OrganizerApplication> findByCollegeIdAndStatusOrderByCreatedAtAsc(
            UUID collegeId, Status status);

    List<OrganizerApplication> findByStatusOrderByCreatedAtAsc(Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from OrganizerApplication a where a.id = :id")
    Optional<OrganizerApplication> findByIdForUpdate(@Param("id") UUID id);
}
