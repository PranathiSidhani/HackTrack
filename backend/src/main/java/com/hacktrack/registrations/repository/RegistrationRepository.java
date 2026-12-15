
package com.hacktrack.registrations.repository;

import com.hacktrack.registrations.entity.Registration;
import com.hacktrack.registrations.entity.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationRepository
        extends JpaRepository<Registration, UUID> {

    List<Registration> findByHackathonId(UUID hackathonId);

    List<Registration> findByTeamId(UUID teamId);

    List<Registration> findBySubmittedByStudentId(
            UUID studentId
    );

    Optional<Registration> findByHackathonIdAndTeamId(
            UUID hackathonId,
            UUID teamId
    );

    List<Registration> findByHackathonIdAndStatus(
            UUID hackathonId,
            RegistrationStatus status
    );
}
