package com.hacktrack.hackathons.repository;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.entity.HackathonStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface HackathonRepository extends
        JpaRepository<Hackathon, UUID>,
        JpaSpecificationExecutor<Hackathon> {

    List<Hackathon> findByCreatedBy(UUID createdBy);

    List<Hackathon> findByStatus(HackathonStatus status);

    List<Hackathon> findByCreatedByAndStatus(
            UUID createdBy,
            HackathonStatus status
    );
}