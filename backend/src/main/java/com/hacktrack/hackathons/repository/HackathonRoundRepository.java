
package com.hacktrack.hackathons.repository;

import com.hacktrack.hackathons.entity.HackathonRound;
import com.hacktrack.hackathons.entity.RoundStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HackathonRoundRepository
        extends JpaRepository<HackathonRound, UUID> {

    List<HackathonRound> findByHackathonIdOrderByRoundNumberAsc(
            UUID hackathonId
    );

    Optional<HackathonRound> findByHackathonIdAndRoundNumber(
            UUID hackathonId,
            Integer roundNumber
    );

    boolean existsByHackathonIdAndStatus(
            UUID hackathonId,
            RoundStatus status
    );
}
