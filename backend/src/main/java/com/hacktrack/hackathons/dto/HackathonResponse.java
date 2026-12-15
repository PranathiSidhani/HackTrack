
package com.hacktrack.hackathons.dto;

import com.hacktrack.hackathons.entity.HackathonMode;
import com.hacktrack.hackathons.entity.HackathonStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record HackathonResponse(

    UUID id,
    UUID createdBy,
    String title,
    String description,
    String domain,
    HackathonMode mode,
    String venue,
    String city,
    String state,
    String country,
    String onlineUrl,
    OffsetDateTime startDate,
    OffsetDateTime endDate,
    OffsetDateTime registrationStart,
    OffsetDateTime registrationDeadline,
    BigDecimal registrationFee,
    String currency,
    Integer minTeamSize,
    Integer maxTeamSize,
    String eligibilityDescription,
    HackathonStatus status,
    String registrationStatus,
    String eventStatus,
    OffsetDateTime publishedAt,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt

) {}
