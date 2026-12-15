package com.hacktrack.payment.controller;

import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.repository.QrTicketRepository;
import com.hacktrack.payment.security.CurrentUserResolver;
import com.hacktrack.payment.service.PaymentAndTicketService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final QrTicketRepository ticketRepo;
    private final PaymentAndTicketService paymentService;
    private final CurrentUserResolver currentUserResolver;

    public TicketController(
            QrTicketRepository ticketRepo,
            PaymentAndTicketService paymentService,
            CurrentUserResolver currentUserResolver) {
        this.ticketRepo = ticketRepo;
        this.paymentService = paymentService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiEnvelope<List<StudentTicketResponse>>> getMyTickets(Authentication authentication) {
        UUID studentId = currentUserResolver.resolveStudentId(authentication);
        List<StudentTicketResponse> tickets = ticketRepo.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(paymentService::toTicketResponse)
                .toList();
        return ResponseEntity.ok(ApiEnvelope.ok("Tickets retrieved", tickets));
    }

    @GetMapping("/registration/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiEnvelope<List<StudentTicketResponse>>> getTicketsForRegistration(
            @PathVariable("id") UUID registrationId,
            Authentication authentication) {
        UUID studentId = currentUserResolver.resolveStudentId(authentication);
        List<StudentTicketResponse> tickets = ticketRepo.findByRegistrationIdOrderByCreatedAtAsc(registrationId).stream()
                .filter(t -> t.getStudentId().equals(studentId))
                .map(paymentService::toTicketResponse)
                .toList();
        if (tickets.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No ticket found for this registration");
        }
        return ResponseEntity.ok(ApiEnvelope.ok("Registration ticket retrieved", tickets));
    }

    @PostMapping("/{id}/regenerate")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiEnvelope<StudentTicketResponse>> regenerateTicket(
            @PathVariable UUID id,
            Authentication authentication) {
        UUID studentId = currentUserResolver.resolveStudentId(authentication);
        StudentTicketResponse regenerated = paymentService.regenerateTicket(id, studentId);
        return ResponseEntity.ok(ApiEnvelope.ok("Ticket regenerated", regenerated));
    }

    @PostMapping("/validate")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<ApiEnvelope<TicketScanResponse>> validateTicketForCheckIn(
            @RequestBody TicketScanRequest request,
            Authentication authentication) {
        UUID validatorUserId = currentUserResolver.resolveUserId(authentication);
        TicketScanResponse result = paymentService.scanAndValidateTicket(request, validatorUserId, false);
        return ResponseEntity.ok(ApiEnvelope.ok(result.message(), result));
    }

    @PostMapping("/check-in")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<ApiEnvelope<TicketScanResponse>> checkInTicket(
            @RequestBody TicketScanRequest request,
            Authentication authentication) {
        UUID validatorUserId = currentUserResolver.resolveUserId(authentication);
        TicketScanResponse result = paymentService.scanAndValidateTicket(request, validatorUserId, true);
        return ResponseEntity.ok(ApiEnvelope.ok(result.message(), result));
    }
}