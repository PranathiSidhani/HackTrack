
package com.hacktrack.hackathons;

import com.hacktrack.hackathons.dto.HackathonRequest;
import com.hacktrack.hackathons.dto.HackathonResponse;
import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.entity.HackathonMode;
import com.hacktrack.hackathons.entity.HackathonStatus;
import com.hacktrack.hackathons.repository.HackathonRepository;
import com.hacktrack.hackathons.repository.HackathonSpecification;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class HackathonService {

    private final HackathonRepository hackathonRepository;

    public HackathonResponse createHackathon(
            HackathonRequest request,
            UUID organizerId) {

        validateHackathon(request);

        Hackathon hackathon = new Hackathon();

        hackathon.setCreatedBy(organizerId);
        updateHackathonFields(hackathon, request);

        hackathon.setStatus(HackathonStatus.DRAFT);

        return toResponse(hackathonRepository.save(hackathon));
    }

    public HackathonResponse updateHackathon(
            UUID hackathonId,
            HackathonRequest request,
            UUID organizerId) {

        Hackathon hackathon = getOwnedHackathon(
                hackathonId, organizerId
        );

        if (hackathon.getStatus() != HackathonStatus.DRAFT
                && hackathon.getStatus() != HackathonStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "This hackathon cannot be edited in its current status"
            );
        }

        validateHackathon(request);
        updateHackathonFields(hackathon, request);

        return toResponse(hackathonRepository.save(hackathon));
    }

    @Transactional(readOnly = true)
    public HackathonResponse getHackathon(UUID hackathonId) {

        Hackathon hackathon = hackathonRepository.findById(hackathonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));

        return toResponse(hackathon);
    }

    @Transactional(readOnly = true)
    public List<HackathonResponse> getOrganizerHackathons(
            UUID organizerId) {

        return hackathonRepository.findByCreatedBy(organizerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HackathonResponse> getPublishedHackathons() {

        return hackathonRepository.findByStatus(
                        HackathonStatus.PUBLISHED
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Search, filter, sort and paginate published hackathons
    @Transactional(readOnly = true)
    public Page<HackathonResponse> searchPublishedHackathons(
            String keyword,
            String domain,
            HackathonMode mode,
            String city,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Pageable pageable) {

        return hackathonRepository.findAll(
                HackathonSpecification.search(
                        keyword,
                        domain,
                        mode,
                        city,
                        startDate,
                        endDate
                ),
                pageable
        ).map(this::toResponse);
    }

    public HackathonResponse publishHackathon(
            UUID hackathonId,
            UUID organizerId) {

        Hackathon hackathon = getOwnedHackathon(
                hackathonId, organizerId
        );

        if (hackathon.getStatus() != HackathonStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft hackathons can be published"
            );
        }

        validateHackathonDates(hackathon);

        hackathon.setStatus(HackathonStatus.PUBLISHED);
        hackathon.setPublishedAt(OffsetDateTime.now());

        return toResponse(hackathonRepository.save(hackathon));
    }

    public HackathonResponse cancelHackathon(
            UUID hackathonId,
            UUID organizerId) {

        Hackathon hackathon = getOwnedHackathon(
                hackathonId, organizerId
        );

        if (hackathon.getStatus() == HackathonStatus.CANCELLED
                || hackathon.getStatus() == HackathonStatus.COMPLETED) {
            throw new IllegalStateException(
                    "This hackathon cannot be cancelled"
            );
        }

        hackathon.setStatus(HackathonStatus.CANCELLED);

        return toResponse(hackathonRepository.save(hackathon));
    }

    private Hackathon getOwnedHackathon(
            UUID hackathonId,
            UUID organizerId) {

        Hackathon hackathon = hackathonRepository.findById(hackathonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hackathon not found"
                ));

        if (!hackathon.getCreatedBy().equals(organizerId)) {
            throw new SecurityException(
                    "You are not authorized to manage this hackathon"
            );
        }

        return hackathon;
    }

    private void validateHackathon(HackathonRequest request) {

        if (!request.endDate().isAfter(request.startDate())) {
            throw new IllegalArgumentException(
                    "End date must be after start date"
            );
        }

        if (request.registrationDeadline().isAfter(request.endDate())) {
            throw new IllegalArgumentException(
                    "Registration deadline cannot be after hackathon end date"
            );
        }

        if (request.registrationStart() != null
                && request.registrationStart().isAfter(
                        request.registrationDeadline())) {
            throw new IllegalArgumentException(
                    "Registration start cannot be after registration deadline"
            );
        }

        if (request.maxTeamSize() < request.minTeamSize()) {
            throw new IllegalArgumentException(
                    "Maximum team size cannot be smaller than minimum team size"
            );
        }
    }

    private void validateHackathonDates(Hackathon hackathon) {

        if (hackathon.getStartDate() == null
                || hackathon.getEndDate() == null
                || hackathon.getRegistrationDeadline() == null) {
            throw new IllegalArgumentException(
                    "Hackathon dates are required before publishing"
            );
        }

        if (!hackathon.getEndDate().isAfter(hackathon.getStartDate())) {
            throw new IllegalArgumentException(
                    "End date must be after start date"
            );
        }

        if (hackathon.getRegistrationDeadline()
                .isAfter(hackathon.getEndDate())) {
            throw new IllegalArgumentException(
                    "Registration deadline cannot be after hackathon end date"
            );
        }
    }

    private void updateHackathonFields(
            Hackathon hackathon,
            HackathonRequest request) {

        hackathon.setTitle(request.title());
        hackathon.setDescription(request.description());
        hackathon.setDomain(request.domain());
        hackathon.setMode(request.mode());
        hackathon.setVenue(request.venue());
        hackathon.setCity(request.city());
        hackathon.setState(request.state());
        hackathon.setCountry(
                request.country() == null ? "India" : request.country()
        );
        hackathon.setOnlineUrl(request.onlineUrl());
        hackathon.setStartDate(request.startDate());
        hackathon.setEndDate(request.endDate());
        hackathon.setRegistrationStart(request.registrationStart());
        hackathon.setRegistrationDeadline(request.registrationDeadline());
        hackathon.setRegistrationFee(request.registrationFee());
        hackathon.setCurrency(
                request.currency() == null ? "INR" : request.currency()
        );
        hackathon.setMinTeamSize(request.minTeamSize());
        hackathon.setMaxTeamSize(request.maxTeamSize());
        hackathon.setEligibilityDescription(
                request.eligibilityDescription()
        );
    }

    
private HackathonResponse toResponse(Hackathon hackathon) {

    OffsetDateTime now = OffsetDateTime.now();

    // Calculate registration status
    String registrationStatus;

    if (hackathon.getRegistrationStart() != null
            && now.isBefore(hackathon.getRegistrationStart())) {

        registrationStatus = "NOT_STARTED";

    } else if (now.isAfter(hackathon.getRegistrationDeadline())) {

        registrationStatus = "CLOSED";

    } else {

        registrationStatus = "OPEN";
    }

    // Calculate event status
    String eventStatus;

    if (now.isBefore(hackathon.getStartDate())) {

        eventStatus = "UPCOMING";

    } else if (now.isAfter(hackathon.getEndDate())) {

        eventStatus = "COMPLETED";

    } else {

        eventStatus = "ONGOING";
    }

    return new HackathonResponse(
            hackathon.getId(),
            hackathon.getCreatedBy(),
            hackathon.getTitle(),
            hackathon.getDescription(),
            hackathon.getDomain(),
            hackathon.getMode(),
            hackathon.getVenue(),
            hackathon.getCity(),
            hackathon.getState(),
            hackathon.getCountry(),
            hackathon.getOnlineUrl(),
            hackathon.getStartDate(),
            hackathon.getEndDate(),
            hackathon.getRegistrationStart(),
            hackathon.getRegistrationDeadline(),
            hackathon.getRegistrationFee(),
            hackathon.getCurrency(),
            hackathon.getMinTeamSize(),
            hackathon.getMaxTeamSize(),
            hackathon.getEligibilityDescription(),
            hackathon.getStatus(),
            registrationStatus,
            eventStatus,
            hackathon.getPublishedAt(),
            hackathon.getCreatedAt(),
            hackathon.getUpdatedAt()
    );
}

}
