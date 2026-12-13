package com.hacktrack.payment.service;

import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.entity.*;
import com.hacktrack.payment.repository.*;
import com.hacktrack.payment.util.PaymentCryptoUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
public class PaymentAndTicketService {

    private final PaymentOrderRepository orderRepo;
    private final PaymentTransactionRepository txRepo;
    private final PaymentWebhookEventRepository webhookRepo;
    private final QrTicketRepository ticketRepo;
    private final TicketValidationLogRepository validationLogRepo;
    private final HackTrackLookupRepository lookupRepo;
    private final RazorpayGatewayClient razorpayGateway;
    private final ObjectMapper objectMapper;

    @Value("${razorpay.key.id}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    @Value("${razorpay.webhook.secret}")
    private String razorpayWebhookSecret;

    @Value("${app.ticket.hmac.secret}")
    private String ticketHmacSecret;

    public PaymentAndTicketService(
            PaymentOrderRepository orderRepo,
            PaymentTransactionRepository txRepo,
            PaymentWebhookEventRepository webhookRepo,
            QrTicketRepository ticketRepo,
            TicketValidationLogRepository validationLogRepo,
            HackTrackLookupRepository lookupRepo,
            RazorpayGatewayClient razorpayGateway,
            ObjectMapper objectMapper) {
        this.orderRepo = orderRepo;
        this.txRepo = txRepo;
        this.webhookRepo = webhookRepo;
        this.ticketRepo = ticketRepo;
        this.validationLogRepo = validationLogRepo;
        this.lookupRepo = lookupRepo;
        this.razorpayGateway = razorpayGateway;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public RegistrationPaymentSummaryResponse getRegistrationPaymentSummary(UUID registrationId, UUID studentId, boolean isAdmin) {
        var ctx = lookupRepo.findRegistrationContext(registrationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found"));

        if (!isAdmin && !lookupRepo.isStudentInRegistrationTeam(registrationId, studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to view this registration");
        }

        var members = lookupRepo.findTeamMembers(ctx.teamId()).stream()
                .map(m -> new TeamMemberSummary(m.studentId(), m.fullName(), m.email(), m.memberRole()))
                .toList();

        var paidOrder = orderRepo.findFirstByRegistrationIdAndStatus(registrationId, "PAID");
        String confirmedPaymentRef = paidOrder.map(o ->
                txRepo.findByRegistrationIdOrderByCreatedAtDesc(registrationId).stream()
                        .filter(tx -> "CAPTURED".equals(tx.getStatus()))
                        .findFirst()
                        .map(PaymentTransaction::getRazorpayPaymentId)
                        .orElse(o.getRazorpayOrderId())
        ).orElse(null);

        return new RegistrationPaymentSummaryResponse(
                ctx.registrationId(),
                ctx.hackathonId(),
                ctx.hackathonTitle(),
                ctx.teamId(),
                ctx.teamName(),
                ctx.registrationStatus(),
                ctx.registrationFee(),
                ctx.currency(),
                ctx.leaderStudentId().equals(studentId),
                paidOrder.isPresent() || "CONFIRMED".equals(ctx.registrationStatus()),
                confirmedPaymentRef,
                members
        );
    }

    @Transactional
    public CreateOrderResponse createOrder(UUID registrationId, UUID studentId) {
        if (registrationId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "registrationId is required");
        }

        var ctx = lookupRepo.findRegistrationContext(registrationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found"));

        if (!ctx.leaderStudentId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the team leader can initiate payment");
        }

        if ("CONFIRMED".equals(ctx.registrationStatus())
                || orderRepo.findFirstByRegistrationIdAndStatus(registrationId, "PAID").isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Registration is already paid");
        }

        long amountPaise = ctx.registrationFee()
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();
        if (amountPaise <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No payment required for a free hackathon");
        }

        String currency = ctx.currency().trim().toUpperCase();
        String receipt = "rcpt_" + registrationId.toString().substring(0, 8) + "_" + System.currentTimeMillis();

        try {
            var rzpOrder = razorpayGateway.createOrder(amountPaise, currency, receipt, registrationId.toString());

            PaymentOrder saved = orderRepo.save(PaymentOrder.builder()
                    .registrationId(registrationId)
                    .initiatedByStudentId(studentId)
                    .razorpayOrderId(rzpOrder.id())
                    .amountPaise(amountPaise)
                    .currency(currency)
                    .status("CREATED")
                    .receipt(receipt)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build());

            return new CreateOrderResponse(
                    saved.getId(),
                    razorpayKeyId,
                    rzpOrder.id(),
                    amountPaise,
                    currency,
                    registrationId
            );
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to create Razorpay order");
        }
    }

    @Transactional
    public PaymentDetailsResponse verifyPayment(VerifyPaymentRequest req, UUID studentId) {
        if (req == null || req.razorpayOrderId() == null || req.razorpayPaymentId() == null || req.razorpaySignature() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing Razorpay payment verification fields");
        }

        PaymentOrder order = orderRepo.findByRazorpayOrderIdForUpdate(req.razorpayOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment order not found"));

        if (!order.getInitiatedByStudentId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the initiating team leader can verify this order");
        }

        // Never overwrite an already PAID order even if a subsequent invalid signature arrives
        if ("PAID".equals(order.getStatus())) {
            String existingPaymentId = txRepo.findByRegistrationIdOrderByCreatedAtDesc(order.getRegistrationId()).stream()
                    .filter(tx -> "CAPTURED".equals(tx.getStatus()))
                    .findFirst()
                    .map(PaymentTransaction::getRazorpayPaymentId)
                    .orElse(req.razorpayPaymentId());
            return toPaymentDetails(order, existingPaymentId);
        }

        String expectedSig = PaymentCryptoUtil.hmacSha256Hex(
                req.razorpayOrderId() + "|" + req.razorpayPaymentId(),
                razorpayKeySecret
        );

        if (!PaymentCryptoUtil.constantTimeEquals(expectedSig, req.razorpaySignature())) {
            if (!"PAID".equals(order.getStatus())) {
                order.setStatus("FAILED");
                orderRepo.save(order);
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment signature verification failed");
        }

        // Validate captured payment amount, currency, and order binding from Razorpay
        RazorpayGatewayClient.GatewayPayment fetchedPayment;
        try {
            fetchedPayment = razorpayGateway.fetchPayment(req.razorpayPaymentId());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to fetch payment details from Razorpay");
        }

        validateAmountCurrencyAndOrder(order, fetchedPayment.orderId(), fetchedPayment.amountPaise(), fetchedPayment.currency());

        if (!"captured".equalsIgnoreCase(fetchedPayment.status()) && !"authorized".equalsIgnoreCase(fetchedPayment.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment is not captured at Razorpay");
        }

        finalizePaidOrder(order, req.razorpayPaymentId(), req.razorpaySignature(), "FRONTEND_VERIFY");
        return toPaymentDetails(order, req.razorpayPaymentId());
    }

    @Transactional
    public void processWebhook(String rawBody, String signature, String eventId) {
        if (signature == null || signature.isBlank() || eventId == null || eventId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing webhook verification headers");
        }

        String expectedSig = PaymentCryptoUtil.hmacSha256Hex(rawBody, razorpayWebhookSecret);
        if (!PaymentCryptoUtil.constantTimeEquals(expectedSig, signature)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook signature");
        }

        if (webhookRepo.existsByEventId(eventId)) {
            return;
        }

        JsonNode root = objectMapper.readTree(rawBody);
        String eventType = root.path("event").asString("");
        JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
        String razorpayPaymentId = paymentEntity.path("id").asString("");
        String razorpayOrderId = paymentEntity.path("order_id").asString("");
        long webhookAmountPaise = paymentEntity.path("amount").asLong(-1L);
        String webhookCurrency = paymentEntity.path("currency").asString("");

        try {
            webhookRepo.saveAndFlush(PaymentWebhookEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .razorpayOrderId(razorpayOrderId)
                    .razorpayPaymentId(razorpayPaymentId)
                    .payload(rawBody)
                    .processedAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException duplicateConcurrentEvent) {
            // Another concurrent request already claimed and processed this eventId
            return;
        }

        PaymentOrder order = orderRepo.findByRazorpayOrderIdForUpdate(razorpayOrderId).orElse(null);
        if (order == null) {
            return;
        }

        if ("payment.captured".equals(eventType)) {
            validateAmountCurrencyAndOrder(order, razorpayOrderId, webhookAmountPaise, webhookCurrency);
            if (!"PAID".equals(order.getStatus())) {
                finalizePaidOrder(order, razorpayPaymentId, null, "WEBHOOK");
            }
        } else if ("payment.failed".equals(eventType)) {
            if (!"PAID".equals(order.getStatus())) {
                order.setStatus("FAILED");
                orderRepo.save(order);
            }
        }
    }

    private void validateAmountCurrencyAndOrder(PaymentOrder order, String actualOrderId, long actualAmountPaise, String actualCurrency) {
        if (actualOrderId != null && !actualOrderId.isBlank() && !order.getRazorpayOrderId().equals(actualOrderId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment order ID mismatch");
        }
        if (actualAmountPaise != order.getAmountPaise()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Captured payment amount does not match order amount");
        }
        String expectedCurrency = order.getCurrency().trim().toUpperCase();
        String receivedCurrency = actualCurrency == null ? "" : actualCurrency.trim().toUpperCase();
        if (!expectedCurrency.equals(receivedCurrency)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Captured payment currency does not match order currency");
        }
    }

    private void finalizePaidOrder(PaymentOrder order, String razorpayPaymentId, String signature, String source) {
        PaymentTransaction tx = txRepo.findByRazorpayPaymentId(razorpayPaymentId).orElseGet(() -> {
            try {
                return txRepo.saveAndFlush(PaymentTransaction.builder()
                        .paymentOrderId(order.getId())
                        .registrationId(order.getRegistrationId())
                        .razorpayPaymentId(razorpayPaymentId)
                        .razorpayOrderId(order.getRazorpayOrderId())
                        .razorpaySignature(signature)
                        .amountPaise(order.getAmountPaise())
                        .currency(order.getCurrency().trim())
                        .status("CAPTURED")
                        .verifiedVia(source)
                        .createdAt(Instant.now())
                        .build());
            } catch (DataIntegrityViolationException concurrentInsert) {
                return txRepo.findByRazorpayPaymentId(razorpayPaymentId)
                        .orElseThrow(() -> concurrentInsert);
            }
        });

        order.setStatus("PAID");
        orderRepo.save(order);

        lookupRepo.markRegistrationConfirmed(order.getRegistrationId());

        var ctx = lookupRepo.findRegistrationContext(order.getRegistrationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found"));

        List<UUID> memberStudentIds = lookupRepo.findTeamMemberStudentIds(ctx.teamId());

        for (UUID memberStudentId : memberStudentIds) {
            boolean alreadyIssued = ticketRepo
                    .findFirstByRegistrationIdAndStudentIdAndStatusIn(
                            order.getRegistrationId(),
                            memberStudentId,
                            List.of("ACTIVE", "CHECKED_IN")
                    )
                    .isPresent();
            if (!alreadyIssued) {
                issueSingleTicket(order.getRegistrationId(), ctx.hackathonId(), memberStudentId, tx.getId(), 1);
            }
        }
    }

    private QrTicket issueSingleTicket(UUID registrationId, UUID hackathonId, UUID studentId, UUID txId, int version) {
        String ticketCode = "HT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String opaqueToken = buildOpaqueToken(ticketCode, studentId, registrationId, version);
        String tokenHash = PaymentCryptoUtil.sha256Hex(opaqueToken);

        return ticketRepo.save(QrTicket.builder()
                .ticketCode(ticketCode)
                .tokenHash(tokenHash)
                .tokenVersion(version)
                .registrationId(registrationId)
                .hackathonId(hackathonId)
                .studentId(studentId)
                .paymentTransactionId(txId)
                .status("ACTIVE")
                .createdAt(Instant.now())
                .build());
    }

    @Transactional
    public StudentTicketResponse regenerateTicket(UUID ticketId, UUID studentId) {
        QrTicket existing = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));

        if (!existing.getStudentId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to regenerate this ticket");
        }
        if ("CHECKED_IN".equals(existing.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot regenerate an already checked-in ticket");
        }
        if (!"ACTIVE".equals(existing.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an active ticket can be regenerated");
        }

        existing.setStatus("REVOKED");
        existing.setRevokedReason("Regenerated by student");
        ticketRepo.save(existing);

        QrTicket replacement = issueSingleTicket(
                existing.getRegistrationId(),
                existing.getHackathonId(),
                existing.getStudentId(),
                existing.getPaymentTransactionId(),
                existing.getTokenVersion() + 1
        );
        return toTicketResponse(replacement);
    }

    @Transactional
    public TicketValidationResult validateTicketOwnershipAndStatus(
            String qrToken,
            UUID authenticatedStudentId,
            UUID checkpointId,
            UUID validatorUserId) {

        String tokenHash = PaymentCryptoUtil.sha256Hex(qrToken);
        Optional<QrTicket> opt = ticketRepo.findByTokenHash(tokenHash);

        if (opt.isEmpty()) {
            logValidation(null, tokenHash, validatorUserId, authenticatedStudentId, checkpointId, "INVALID_TOKEN", "Unknown QR token");
            return new TicketValidationResult(false, "INVALID_TOKEN", null, null, null, "Invalid or forged QR ticket");
        }

        QrTicket ticket = opt.get();

        if (!ticket.getStudentId().equals(authenticatedStudentId)) {
            logValidation(ticket.getId(), tokenHash, validatorUserId, authenticatedStudentId, checkpointId, "OWNER_MISMATCH", "Student ID mismatch");
            return new TicketValidationResult(false, "OWNER_MISMATCH", ticket.getId(), ticket.getRegistrationId(), ticket.getHackathonId(), "QR ticket belongs to another student");
        }

        if (!"ACTIVE".equals(ticket.getStatus()) && !"CHECKED_IN".equals(ticket.getStatus())) {
            logValidation(ticket.getId(), tokenHash, validatorUserId, authenticatedStudentId, checkpointId, ticket.getStatus(), "Ticket not active");
            return new TicketValidationResult(false, ticket.getStatus(), ticket.getId(), ticket.getRegistrationId(), ticket.getHackathonId(), "Ticket is " + ticket.getStatus());
        }

        logValidation(ticket.getId(), tokenHash, validatorUserId, authenticatedStudentId, checkpointId, "VALID", "Ownership and payment verified");
        return new TicketValidationResult(true, "VALID", ticket.getId(), ticket.getRegistrationId(), ticket.getHackathonId(), "Valid ticket");
    }

    public String buildOpaqueToken(String ticketCode, UUID studentId, UUID registrationId, int version) {
        String raw = ticketCode + ":" + studentId + ":" + registrationId + ":v" + version;
        return ticketCode + "." + PaymentCryptoUtil.hmacSha256Hex(raw, ticketHmacSecret);
    }

    public StudentTicketResponse toTicketResponse(QrTicket t) {
        String token = buildOpaqueToken(t.getTicketCode(), t.getStudentId(), t.getRegistrationId(), t.getTokenVersion());
        return new StudentTicketResponse(
                t.getId(),
                t.getTicketCode(),
                token,
                t.getRegistrationId(),
                t.getHackathonId(),
                t.getStudentId(),
                t.getStatus(),
                t.getCreatedAt(),
                t.getCheckedInAt()
        );
    }

    public PaymentDetailsResponse toPaymentDetails(PaymentOrder o, String paymentId) {
        return new PaymentDetailsResponse(
                o.getId(),
                o.getRegistrationId(),
                o.getRazorpayOrderId(),
                paymentId,
                o.getAmountPaise(),
                o.getCurrency(),
                o.getStatus(),
                o.getCreatedAt()
        );
    }

    private void logValidation(UUID ticketId, String hash, UUID validatorId, UUID studentId, UUID checkpointId, String result, String notes) {
        validationLogRepo.save(TicketValidationLog.builder()
                .ticketId(ticketId)
                .submittedTokenHash(hash)
                .validatorUserId(validatorId)
                .authenticatedStudentId(studentId)
                .checkpointId(checkpointId)
                .validationResult(result)
                .notes(notes)
                .validatedAt(Instant.now())
                .build());
    }
}