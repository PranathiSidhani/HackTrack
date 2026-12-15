package com.hacktrack.payment.controller;

import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.entity.PaymentOrder;
import com.hacktrack.payment.entity.PaymentTransaction;
import com.hacktrack.payment.repository.HackTrackLookupRepository;
import com.hacktrack.payment.repository.PaymentOrderRepository;
import com.hacktrack.payment.repository.PaymentTransactionRepository;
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
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentAndTicketService paymentService;
    private final PaymentOrderRepository orderRepo;
    private final PaymentTransactionRepository txRepo;
    private final HackTrackLookupRepository lookupRepo;
    private final CurrentUserResolver currentUserResolver;

    public PaymentController(
            PaymentAndTicketService paymentService,
            PaymentOrderRepository orderRepo,
            PaymentTransactionRepository txRepo,
            HackTrackLookupRepository lookupRepo,
            CurrentUserResolver currentUserResolver) {
        this.paymentService = paymentService;
        this.orderRepo = orderRepo;
        this.txRepo = txRepo;
        this.lookupRepo = lookupRepo;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping("/orders")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiEnvelope<CreateOrderResponse>> createOrder(
            @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        UUID studentId = currentUserResolver.resolveStudentId(authentication);
        CreateOrderResponse data = paymentService.createOrder(request.registrationId(), studentId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiEnvelope.ok("Payment order created", data));
    }

    @PostMapping("/verify")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiEnvelope<PaymentDetailsResponse>> verifyPayment(
            @RequestBody VerifyPaymentRequest request,
            Authentication authentication) {
        UUID studentId = currentUserResolver.resolveStudentId(authentication);
        PaymentDetailsResponse data = paymentService.verifyPayment(request, studentId);
        return ResponseEntity.ok(ApiEnvelope.ok("Payment verified successfully", data));
    }

    @PostMapping("/webhook")
    public ResponseEntity<ApiEnvelope<Void>> handleWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {
        paymentService.processWebhook(rawPayload, signature, eventId);
        return ResponseEntity.ok(ApiEnvelope.ok("Webhook processed", null));
    }

    @GetMapping("/registration/{id}/summary")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiEnvelope<RegistrationPaymentSummaryResponse>> getRegistrationPaymentSummary(
            @PathVariable("id") UUID registrationId,
            Authentication authentication) {
        boolean isAdmin = hasRole(authentication, "ROLE_ADMIN");
        UUID studentId = isAdmin ? null : currentUserResolver.resolveStudentId(authentication);
        var summary = paymentService.getRegistrationPaymentSummary(registrationId, studentId, isAdmin);
        return ResponseEntity.ok(ApiEnvelope.ok("Registration payment summary retrieved", summary));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiEnvelope<List<PaymentDetailsResponse>>> getMyPayments(Authentication authentication) {
        UUID studentId = currentUserResolver.resolveStudentId(authentication);
        List<PaymentDetailsResponse> list = orderRepo.findByInitiatedByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(o -> paymentService.toPaymentDetails(o, findCapturedPaymentId(o)))
                .toList();
        return ResponseEntity.ok(ApiEnvelope.ok("Student payment history retrieved", list));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiEnvelope<PaymentDetailsResponse>> getPaymentById(
            @PathVariable UUID id,
            Authentication authentication) {
        boolean isAdmin = hasRole(authentication, "ROLE_ADMIN");
        PaymentOrder order = orderRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (!isAdmin) {
            UUID studentId = currentUserResolver.resolveStudentId(authentication);
            if (!lookupRepo.isStudentInRegistrationTeam(order.getRegistrationId(), studentId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
        return ResponseEntity.ok(ApiEnvelope.ok("Payment details retrieved",
                paymentService.toPaymentDetails(order, findCapturedPaymentId(order))));
    }

    @GetMapping("/registration/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiEnvelope<List<PaymentDetailsResponse>>> getPaymentsByRegistration(
            @PathVariable("id") UUID registrationId,
            Authentication authentication) {
        boolean isAdmin = hasRole(authentication, "ROLE_ADMIN");
        if (!isAdmin) {
            UUID studentId = currentUserResolver.resolveStudentId(authentication);
            if (!lookupRepo.isStudentInRegistrationTeam(registrationId, studentId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this registration's payments");
            }
        }
        List<PaymentDetailsResponse> list = orderRepo.findByRegistrationIdOrderByCreatedAtDesc(registrationId).stream()
                .map(o -> paymentService.toPaymentDetails(o, findCapturedPaymentId(o)))
                .toList();
        return ResponseEntity.ok(ApiEnvelope.ok("Registration payments retrieved", list));
    }

    private String findCapturedPaymentId(PaymentOrder order) {
        return txRepo.findByRegistrationIdOrderByCreatedAtDesc(order.getRegistrationId()).stream()
                .filter(tx -> tx.getPaymentOrderId().equals(order.getId()) && "CAPTURED".equals(tx.getStatus()))
                .findFirst()
                .map(PaymentTransaction::getRazorpayPaymentId)
                .orElse(null);
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
    }
}