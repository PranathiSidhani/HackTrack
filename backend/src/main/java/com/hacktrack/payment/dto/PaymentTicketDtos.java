package com.hacktrack.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PaymentTicketDtos {
    private PaymentTicketDtos() {}

    public record ApiEnvelope<T>(boolean success, String message, T data) {
        public static <T> ApiEnvelope<T> ok(String message, T data) {
            return new ApiEnvelope<>(true, message, data);
        }
    }

    public record CreateOrderRequest(UUID registrationId) {}

    public record CreateOrderResponse(
        UUID paymentOrderId,
        String keyId,
        String razorpayOrderId,
        Long amountPaise,
        String currency,
        UUID registrationId
    ) {}

    public record VerifyPaymentRequest(
        String razorpayOrderId,
        String razorpayPaymentId,
        String razorpaySignature
    ) {}

    public record PaymentDetailsResponse(
        UUID id,
        UUID registrationId,
        String razorpayOrderId,
        String razorpayPaymentId,
        Long amountPaise,
        String currency,
        String status,
        Instant createdAt
    ) {}

    public record TeamMemberSummary(
        UUID studentId,
        String name,
        String email,
        String role
    ) {}

    public record RegistrationPaymentSummaryResponse(
        UUID registrationId,
        UUID hackathonId,
        String hackathonTitle,
        UUID teamId,
        String teamName,
        String registrationStatus,
        BigDecimal registrationFee,
        String currency,
        boolean teamLeader,
        boolean alreadyPaid,
        String confirmedPaymentRef,
        List<TeamMemberSummary> members
    ) {}

    public record StudentTicketResponse(
        UUID id,
        String ticketCode,
        String qrToken,
        UUID registrationId,
        UUID hackathonId,
        UUID studentId,
        String status,
        Instant createdAt,
        Instant checkedInAt
    ) {}

    public record TicketScanRequest(
        String qrToken,
        UUID hackathonId,
        UUID checkpointId
    ) {}

    public record TicketScanResponse(
        boolean valid,
        String result,
        UUID ticketId,
        String ticketCode,
        UUID studentId,
        UUID registrationId,
        UUID hackathonId,
        UUID checkpointId,
        UUID validatorUserId,
        Instant checkedInAt,
        Instant validatedAt,
        String message
    ) {}
}