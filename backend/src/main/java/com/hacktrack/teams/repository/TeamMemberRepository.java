
package com.hacktrack.teams.repository;

import com.hacktrack.teams.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamMemberRepository
        extends JpaRepository<TeamMember, UUID> {

    List<TeamMember> findByTeamId(UUID teamId);

    List<TeamMember> findByStudentId(UUID studentId);

    Optional<TeamMember> findByTeamIdAndStudentId(
            UUID teamId,
            UUID studentId
    );

    boolean existsByHackathonIdAndStudentId(
            UUID hackathonId,
            UUID studentId
    );
}
