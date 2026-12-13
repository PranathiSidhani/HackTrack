
package com.hacktrack.hackathons.dto;

import com.hacktrack.hackathons.entity.HackathonMode;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record HackathonRequest(

    @NotBlank(message = "Hackathon title is required")
    @Size(max = 200, message = "Title cannot exceed 200 characters")
    String title,

    @NotBlank(message = "Description is required")
    String description,

    @Size(max = 100)
    String domain,

    @NotNull(message = "Hackathon mode is required")
    HackathonMode mode,

    String venue,
    String city,
    String state,

    @Size(max = 100)
    String country,

    String onlineUrl,

    @NotNull(message = "Start date is required")
    OffsetDateTime startDate,

    @NotNull(message = "End date is required")
    OffsetDateTime endDate,

    OffsetDateTime registrationStart,

    @NotNull(message = "Registration deadline is required")
    OffsetDateTime registrationDeadline,

    @NotNull(message = "Registration fee is required")
    @DecimalMin(value = "0.00", message = "Registration fee cannot be negative")
    @Digits(integer = 8, fraction = 2)
    BigDecimal registrationFee,

    @Size(min = 3, max = 3)
    String currency,

    @NotNull
    @Min(1)
    Integer minTeamSize,

    @NotNull
    @Min(1)
    @Max(20)
    Integer maxTeamSize,

    String eligibilityDescription
) {}
