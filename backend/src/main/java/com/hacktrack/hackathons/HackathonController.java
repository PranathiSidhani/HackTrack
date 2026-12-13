
package com.hacktrack.hackathons;

import com.hacktrack.hackathons.dto.HackathonRequest;
import com.hacktrack.hackathons.dto.HackathonResponse;
import com.hacktrack.hackathons.entity.HackathonMode;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hackathons")
@RequiredArgsConstructor
public class HackathonController {

    private final HackathonService hackathonService;

    // Create a hackathon
    @PostMapping
    public ResponseEntity<HackathonResponse> createHackathon(
            @Valid @RequestBody HackathonRequest request) {

        // Temporary integration placeholder.
        UUID organizerId = UUID.fromString(
                "00000000-0000-0000-0000-000000000001"
        );

        HackathonResponse response =
                hackathonService.createHackathon(request, organizerId);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Search, filter, sort and paginate published hackathons
    @GetMapping("/search")
    public ResponseEntity<Page<HackathonResponse>> searchHackathons(

            @RequestParam(required = false) String keyword,

            @RequestParam(required = false) String domain,

            @RequestParam(required = false) HackathonMode mode,

            @RequestParam(required = false) String city,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime endDate,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size,

            @RequestParam(defaultValue = "startDate") String sortBy,

            @RequestParam(defaultValue = "asc") String direction) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }

        List<String> allowedSortFields = List.of(
                "title",
                "startDate",
                "endDate",
                "registrationDeadline",
                "registrationFee",
                "createdAt"
        );

        if (!allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sort field"
            );
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Direction must be asc or desc"
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );

        return ResponseEntity.ok(
                hackathonService.searchPublishedHackathons(
                        keyword,
                        domain,
                        mode,
                        city,
                        startDate,
                        endDate,
                        pageable
                )
        );
    }

    // Get all published hackathons
    @GetMapping
    public ResponseEntity<List<HackathonResponse>> getPublishedHackathons() {

        return ResponseEntity.ok(
                hackathonService.getPublishedHackathons()
        );
    }

    // Get hackathon details
    @GetMapping("/{id}")
    public ResponseEntity<HackathonResponse> getHackathon(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                hackathonService.getHackathon(id)
        );
    }

    // Get organizer's hackathons
    @GetMapping("/organizer")
    public ResponseEntity<List<HackathonResponse>> getOrganizerHackathons() {

        UUID organizerId = UUID.fromString(
                "00000000-0000-0000-0000-000000000001"
        );

        return ResponseEntity.ok(
                hackathonService.getOrganizerHackathons(organizerId)
        );
    }

    // Update a hackathon
    @PutMapping("/{id}")
    public ResponseEntity<HackathonResponse> updateHackathon(
            @PathVariable UUID id,
            @Valid @RequestBody HackathonRequest request) {

        UUID organizerId = UUID.fromString(
                "00000000-0000-0000-0000-000000000001"
        );

        return ResponseEntity.ok(
                hackathonService.updateHackathon(
                        id, request, organizerId
                )
        );
    }

    // Publish a hackathon
    @PatchMapping("/{id}/publish")
    public ResponseEntity<HackathonResponse> publishHackathon(
            @PathVariable UUID id) {

        UUID organizerId = UUID.fromString(
                "00000000-0000-0000-0000-000000000001"
        );

        return ResponseEntity.ok(
                hackathonService.publishHackathon(id, organizerId)
        );
    }

    // Cancel a hackathon
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<HackathonResponse> cancelHackathon(
            @PathVariable UUID id) {

        UUID organizerId = UUID.fromString(
                "00000000-0000-0000-0000-000000000001"
        );

        return ResponseEntity.ok(
                hackathonService.cancelHackathon(id, organizerId)
        );
    }
}
