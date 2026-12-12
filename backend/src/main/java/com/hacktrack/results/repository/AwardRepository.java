
package com.hacktrack.results.repository;

import com.hacktrack.results.entity.Award;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AwardRepository extends JpaRepository<Award, UUID> {

    List<Award> findByHackathonId(UUID hackathonId);

    List<Award> findByTeamId(UUID teamId);

    boolean existsByHackathonIdAndTeamIdAndAwardName(
            UUID hackathonId, UUID teamId, String awardName);
}
