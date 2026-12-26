
package com.hacktrack.organizers.repository;

import com.hacktrack.organizers.entity.OrganizerJuryMember;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizerJuryMemberRepository
        extends JpaRepository<OrganizerJuryMember, UUID> {

    List<OrganizerJuryMember> findByOrganizerIdOrderByCreatedAtDesc(
            UUID organizerId);

    Optional<OrganizerJuryMember> findByOrganizerIdAndJuryUserId(
            UUID organizerId,
            UUID juryUserId);

    boolean existsByOrganizerIdAndJuryUserId(
            UUID organizerId,
            UUID juryUserId);
}
