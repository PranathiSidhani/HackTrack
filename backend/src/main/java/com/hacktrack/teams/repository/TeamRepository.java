
package com.hacktrack.teams.repository;

import com.hacktrack.teams.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeamRepository extends JpaRepository<Team, UUID> {

    List<Team> findByHackathonId(UUID hackathonId);

    List<Team> findByLeaderStudentId(UUID leaderStudentId);

    boolean existsByHackathonIdAndTeamName(
            UUID hackathonId,
            String teamName
    );
}

