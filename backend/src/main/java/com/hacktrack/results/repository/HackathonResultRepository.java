
package com.hacktrack.results.repository;

import com.hacktrack.results.entity.HackathonResult;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HackathonResultRepository
        extends JpaRepository<HackathonResult, UUID> {

    List<HackathonResult> findByHackathonId(UUID hackathonId);

    List<HackathonResult> findByRoundIdOrderByFinalRankAsc(
            UUID roundId);

    List<HackathonResult> findByTeamId(UUID teamId);

    Optional<HackathonResult> findByHackathonIdAndTeamIdAndRoundId(
            UUID hackathonId, UUID teamId, UUID roundId);
}
