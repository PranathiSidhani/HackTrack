
package com.hacktrack.teams.repository;

import com.hacktrack.teams.entity.TeamInvitation;
import com.hacktrack.teams.entity.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeamInvitationRepository
        extends JpaRepository<TeamInvitation, UUID> {

    List<TeamInvitation> findByInvitedStudentId(
            UUID invitedStudentId
    );

    List<TeamInvitation> findByTeamId(UUID teamId);

    List<TeamInvitation> findByInvitedStudentIdAndStatus(
            UUID invitedStudentId,
            InvitationStatus status
    );
    boolean existsByTeamIdAndInvitedStudentIdAndStatus(
        UUID teamId,
        UUID invitedStudentId,
        InvitationStatus status
);
}
