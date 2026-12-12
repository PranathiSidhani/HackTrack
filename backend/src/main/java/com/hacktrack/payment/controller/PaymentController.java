package com.hacktrack.payment.controller;

import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.entity.PaymentOrder;
import com.hacktrack.payment.entity.PaymentTransaction;
import com.hacktrack.payment.repository.PaymentOrderRepository;
import com.hacktrack.payment.repository.PaymentTransactionRepository;
import com.hacktrack.payment.security.CurrentUserResolver;
import com.hacktrack.payment.service.PaymentAndTicketService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    private final CurrentUserResolver currentUserResolver;

    public PaymentController(
            PaymentAndTicketService paymentService,
            PaymentOrderRepository orderRepo,
            PaymentTransactionRepository txRepo,
            CurrentUserResolver currentUserResolver) {
        this.paymentService = paymentService;
        this.orderRepo = orderRepo;
        this.txRepo = txRepo;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping("/orders")
    public ResponseEntity<ApiEnvelope<CreateOrderResponse>> createOrder(
            @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        UUID studentId = currentUserResolver.resolveStudentId(authentication);
        CreateOrderResponse data = paymentService.createOrder(request.registrationId(), studentId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiEnvelope.ok("Payment order created", data));
    }

    @PostMapping("/verify")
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

    @GetMapping("/{id}")
    public ResponseEntity<ApiEnvelope<PaymentDetailsResponse>> getPaymentById(
            @PathVariable UUID id,
            Authentication authentication) {
        UUID studentId = currentUserResolver.resolveStudentId(authentication);
        PaymentOrder order = orderRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (!order.getInitiatedByStudentId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        String txId = txRepo.findByRegistrationIdOrderByCreatedAtDesc(order.getRegistrationId()).stream()
                .findFirst().map(PaymentTransaction::getRazorpayPaymentId).orElse(null);
        return ResponseEntity.ok(ApiEnvelope.ok("Payment details retrieved", paymentService.toPaymentDetails(order, txId)));
    }

    @GetMapping("/registration/{id}")
    public ResponseEntity<ApiEnvelope<List<PaymentDetailsResponse>>> getPaymentsByRegistration(
            @PathVariable("id") UUID registrationId) {
        List<PaymentDetailsResponse> list = orderRepo.findByRegistrationIdOrderByCreatedAtDesc(registrationId).stream()
                .map(o -> paymentService.toPaymentDetails(o, null))
                .toList();
        return ResponseEntity.ok(ApiEnvelope.ok("Registration payments retrieved", list));
    }
}