package com.hacktrack.payment.service;

import com.hacktrack.payment.entity.PaymentOrder;
import com.hacktrack.payment.entity.PaymentTransaction;
import com.hacktrack.payment.entity.PaymentWebhookEvent;
import com.hacktrack.payment.repository.PaymentOrderRepository;
import com.hacktrack.payment.repository.PaymentTransactionRepository;
import com.hacktrack.payment.repository.PaymentWebhookEventRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentFailureStateService {

    private final PaymentOrderRepository orderRepo;
    private final PaymentTransactionRepository txRepo;
    private final PaymentWebhookEventRepository webhookRepo;

    public PaymentFailureStateService(
            PaymentOrderRepository orderRepo,
            PaymentTransactionRepository txRepo,
            PaymentWebhookEventRepository webhookRepo) {
        this.orderRepo = orderRepo;
        this.txRepo = txRepo;
        this.webhookRepo = webhookRepo;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordOrderFailure(UUID orderId, String razorpayPaymentId, String signature, String verifiedVia, String reason) {
        PaymentOrder order = orderRepo.findById(orderId).orElse(null);
        if (order == null || "PAID".equals(order.getStatus())) {
            return;
        }
        order.setStatus("FAILED");
        orderRepo.save(order);

        if (razorpayPaymentId != null && !razorpayPaymentId.isBlank()
                && txRepo.findByRazorpayPaymentId(razorpayPaymentId).isEmpty()) {
            try {
                txRepo.save(PaymentTransaction.builder()
                        .paymentOrderId(order.getId())
                        .registrationId(order.getRegistrationId())
                        .razorpayPaymentId(razorpayPaymentId)
                        .razorpayOrderId(order.getRazorpayOrderId())
                        .razorpaySignature(signature)
                        .amountPaise(order.getAmountPaise())
                        .currency(order.getCurrency().trim())
                        .status("FAILED")
                        .failureReason(reason)
                        .verifiedVia(verifiedVia)
                        .createdAt(Instant.now())
                        .build());
            } catch (DataIntegrityViolationException ignored) {
                // Already recorded by a concurrent request
            }
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordWebhookFailure(String eventId, String errorMessage) {
        recordWebhookFailure(eventId, "unknown", null, null, "{}", errorMessage);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordWebhookFailure(
            String eventId,
            String eventType,
            String razorpayOrderId,
            String razorpayPaymentId,
            String rawBody,
            String errorMessage) {
        PaymentWebhookEvent event = webhookRepo.findByEventId(eventId).orElse(null);
        if (event != null) {
            if (!"PROCESSED".equals(event.getStatus())) {
                event.setStatus("FAILED");
                event.setErrorMessage(errorMessage);
                webhookRepo.save(event);
            }
            return;
        }

        try {
            webhookRepo.save(PaymentWebhookEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType == null || eventType.isBlank() ? "unknown" : eventType)
                    .razorpayOrderId(razorpayOrderId)
                    .razorpayPaymentId(razorpayPaymentId)
                    .payload(rawBody == null ? "{}" : rawBody)
                    .status("FAILED")
                    .attemptCount(1)
                    .errorMessage(errorMessage)
                    .receivedAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException concurrentInsert) {
            webhookRepo.findByEventId(eventId).ifPresent(existing -> {
                if (!"PROCESSED".equals(existing.getStatus())) {
                    existing.setStatus("FAILED");
                    existing.setErrorMessage(errorMessage);
                    webhookRepo.save(existing);
                }
            });
        }
    }
}