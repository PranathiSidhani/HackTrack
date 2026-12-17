package com.hacktrack.payment.service;

import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.entity.*;
import com.hacktrack.payment.integration.TicketAttendanceIntegrationPort;
import com.hacktrack.payment.integration.TicketAttendanceIntegrationPort.CheckpointValidationOutcome;
import com.hacktrack.payment.integration.TicketAttendanceIntegrationPort.QrAttendanceCheckInCommand;
import com.hacktrack.payment.repository.*;
import com.hacktrack.payment.util.PaymentCryptoUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@Service
public class PaymentAndTicketService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final PaymentOrderRepository orderRepo;
    private final PaymentTransactionRepository txRepo;
    private final PaymentWebhookEventRepository webhookRepo;
    private final QrTicketRepository ticketRepo;
    private final TicketValidationLogRepository validationLogRepo;
    private final HackTrackLookupRepository lookupRepo;
    private final RazorpayGatewayClient razorpayGateway;
    private final PaymentFailureStateService failureStateService;
    private final ObjectMapper objectMapper;

    @Value("${razorpay.key.id}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    @Value("${razorpay.webhook.secret}")
    private String razorpayWebhookSecret;

    @Value("${app.ticket.hmac.secret}")
    private String ticketHmacSecret;

    @Autowired(required = false)
    private TransactionTemplate txTemplate;

    @Autowired(required = false)
    private TicketAttendanceIntegrationPort attendancePort;

    public PaymentAndTicketService(
            PaymentOrderRepository orderRepo,
            PaymentTransactionRepository txRepo,
            PaymentWebhookEventRepository webhookRepo,
            QrTicketRepository ticketRepo,
            TicketValidationLogRepository validationLogRepo,
            HackTrackLookupRepository lookupRepo,
            RazorpayGatewayClient razorpayGateway,
            PaymentFailureStateService failureStateService,
            ObjectMapper objectMapper) {
        this.orderRepo = orderRepo;
        this.txRepo = txRepo;
        this.webhookRepo = webhookRepo;
        this.ticketRepo = ticketRepo;
        this.validationLogRepo = validationLogRepo;
        this.lookupRepo = lookupRepo;
        this.razorpayGateway = razorpayGateway;
        this.failureStateService = failureStateService;
        this.objectMapper = objectMapper;
    }

    public void setAttendancePort(TicketAttendanceIntegrationPort attendancePort) {
        this.attendancePort = attendancePort;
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
                studentId != null && ctx.leaderStudentId().equals(studentId),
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

        Optional<PaymentOrder> existingActive = orderRepo.findFirstByRegistrationIdAndStatusOrderByCreatedAtDesc(registrationId, "CREATED");
        if (existingActive.isPresent()) {
            PaymentOrder existing = existingActive.get();
            if (existing.getAmountPaise() == amountPaise && existing.getCurrency().trim().equalsIgnoreCase(currency)) {
                return new CreateOrderResponse(
                        existing.getId(),
                        razorpayKeyId,
                        existing.getRazorpayOrderId(),
                        existing.getAmountPaise(),
                        currency,
                        registrationId
                );
            }
        }

        String receipt = "rcpt_" + registrationId.toString().substring(0, 8) + "_" + System.currentTimeMillis();

        try {
            var rzpOrder = razorpayGateway.createOrder(amountPaise, currency, receipt, registrationId.toString());

            PaymentOrder saved = orderRepo.saveAndFlush(PaymentOrder.builder()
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
        } catch (DataIntegrityViolationException concurrentOrder) {
            PaymentOrder existing = orderRepo.findFirstByRegistrationIdAndStatusOrderByCreatedAtDesc(registrationId, "CREATED")
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Concurrent payment order already exists"));
            return new CreateOrderResponse(
                    existing.getId(),
                    razorpayKeyId,
                    existing.getRazorpayOrderId(),
                    existing.getAmountPaise(),
                    existing.getCurrency().trim().toUpperCase(),
                    registrationId
            );
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to create Razorpay order");
        }
    }

    public PaymentDetailsResponse verifyPayment(VerifyPaymentRequest req, UUID studentId) {
        if (req == null || req.razorpayOrderId() == null || req.razorpayOrderId().isBlank()
                || req.razorpayPaymentId() == null || req.razorpayPaymentId().isBlank()
                || req.razorpaySignature() == null || req.razorpaySignature().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing Razorpay payment verification fields");
        }

        PaymentOrder order = orderRepo.findByRazorpayOrderId(req.razorpayOrderId())
                .or(() -> txTemplate == null ? orderRepo.findByRazorpayOrderIdForUpdate(req.razorpayOrderId()) : Optional.empty())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment order not found"));

        if (!order.getInitiatedByStudentId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the initiating team leader can verify this order");
        }

        Optional<PaymentTransaction> existingTxOpt = txRepo.findByRazorpayPaymentId(req.razorpayPaymentId());
        if (existingTxOpt.isPresent()) {
            PaymentTransaction existingTx = existingTxOpt.get();
            if (!existingTx.getPaymentOrderId().equals(order.getId())
                    || !existingTx.getRegistrationId().equals(order.getRegistrationId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Razorpay payment ID is already associated with another order");
            }
            if ("CAPTURED".equals(existingTx.getStatus()) && "PAID".equals(order.getStatus())) {
                return toPaymentDetails(order, existingTx.getRazorpayPaymentId());
            }
        }

        if ("PAID".equals(order.getStatus())) {
            String existingPaymentId = txRepo.findByRegistrationIdOrderByCreatedAtDesc(order.getRegistrationId()).stream()
                    .filter(tx -> tx.getPaymentOrderId().equals(order.getId()) && "CAPTURED".equals(tx.getStatus()))
                    .findFirst()
                    .map(PaymentTransaction::getRazorpayPaymentId)
                    .orElse(req.razorpayPaymentId());
            return toPaymentDetails(order, existingPaymentId);
        }

        String expectedSig = PaymentCryptoUtil.hmacSha256Hex(
                req.razorpayOrderId() + "|" + req.razorpayPaymentId(),
                razorpayKeySecret
        );

        // Reject invalid client signatures WITHOUT mutating the legitimate order to FAILED
        // and WITHOUT persisting unverified client-supplied payment IDs into payment_transactions.
        if (!PaymentCryptoUtil.constantTimeEquals(expectedSig, req.razorpaySignature())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment signature verification failed");
        }

        RazorpayGatewayClient.GatewayPayment fetchedPayment;
        try {
            fetchedPayment = razorpayGateway.fetchPayment(req.razorpayPaymentId());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to fetch payment details from Razorpay");
        }

        if (fetchedPayment.id() != null && !fetchedPayment.id().isBlank()
                && !req.razorpayPaymentId().equals(fetchedPayment.id())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Razorpay payment ID mismatch");
        }

        // Verify order, amount, and currency match before attributing any gateway state to this order
        validateAmountCurrencyAndOrder(order, fetchedPayment.orderId(), fetchedPayment.amountPaise(), fetchedPayment.currency());

        if (!"captured".equalsIgnoreCase(fetchedPayment.status())) {
            if ("failed".equalsIgnoreCase(fetchedPayment.status())) {
                failureStateService.recordOrderFailure(
                        order.getId(),
                        req.razorpayPaymentId(),
                        req.razorpaySignature(),
                        "FRONTEND_VERIFY",
                        "Gateway confirmed payment status 'failed'"
                );
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment is not captured at Razorpay (status: " + fetchedPayment.status() + ")");
        }

        if (txTemplate != null) {
            PaymentOrder finalized = txTemplate.execute(status -> {
                PaymentOrder lockedOrder = orderRepo.findByRazorpayOrderIdForUpdate(req.razorpayOrderId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment order not found"));
                finalizePaidOrder(lockedOrder, req.razorpayPaymentId(), req.razorpaySignature(), "FRONTEND_VERIFY");
                return lockedOrder;
            });
            return toPaymentDetails(finalized, req.razorpayPaymentId());
        }
        finalizePaidOrder(order, req.razorpayPaymentId(), req.razorpaySignature(), "FRONTEND_VERIFY");
        return toPaymentDetails(order, req.razorpayPaymentId());
    }

    public void processWebhook(String rawBody, String signature, String eventId) {
        if (rawBody == null || rawBody.isBlank()
                || signature == null || signature.isBlank()
                || eventId == null || eventId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing webhook payload or verification headers");
        }

        String expectedSig = PaymentCryptoUtil.hmacSha256Hex(rawBody, razorpayWebhookSecret);
        if (!PaymentCryptoUtil.constantTimeEquals(expectedSig, signature)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook signature");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawBody);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Malformed webhook JSON payload");
        }

        String eventType = root.path("event").asString("");
        JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
        String razorpayPaymentId = paymentEntity.path("id").asString("");
        String razorpayOrderId = paymentEntity.path("order_id").asString("");
        String paymentStatus = paymentEntity.path("status").asString("");
        long webhookAmountPaise = paymentEntity.path("amount").asLong(-1L);
        String webhookCurrency = paymentEntity.path("currency").asString("");

        if (eventType.isBlank() || razorpayOrderId.isBlank() || razorpayPaymentId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing required payment fields in webhook payload");
        }

        PaymentWebhookEvent webhookEvent = txTemplate != null
                ? txTemplate.execute(s -> claimOrLoadWebhookEvent(eventId, eventType, razorpayOrderId, razorpayPaymentId, rawBody))
                : claimOrLoadWebhookEvent(eventId, eventType, razorpayOrderId, razorpayPaymentId, rawBody);

        if (webhookEvent != null && "PROCESSED".equals(webhookEvent.getStatus())) {
            return;
        }

        try {
            PaymentOrder order = orderRepo.findByRazorpayOrderId(razorpayOrderId)
                    .or(() -> txTemplate == null ? orderRepo.findByRazorpayOrderIdForUpdate(razorpayOrderId) : Optional.empty())
                    .orElse(null);
            if (order == null) {
                // Return 503 Service Unavailable (non-2xx) so Razorpay triggers automatic retries
                // instead of treating a 2xx response as permanently acknowledged.
                String msg = "Payment order not yet available for razorpayOrderId=" + razorpayOrderId;
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, msg);
            }

            if ("payment.captured".equals(eventType)) {
                if (!paymentStatus.isBlank() && !"captured".equalsIgnoreCase(paymentStatus)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Webhook payment.captured had non-captured status: " + paymentStatus);
                }

                Optional<PaymentTransaction> existingTxOpt = txRepo.findByRazorpayPaymentId(razorpayPaymentId);
                if (existingTxOpt.isPresent()) {
                    PaymentTransaction existingTx = existingTxOpt.get();
                    if (!existingTx.getPaymentOrderId().equals(order.getId())
                            || !existingTx.getRegistrationId().equals(order.getRegistrationId())) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Payment ID already bound to another order or registration");
                    }
                }

                validateAmountCurrencyAndOrder(order, razorpayOrderId, webhookAmountPaise, webhookCurrency);
                if (txTemplate != null) {
                    txTemplate.executeWithoutResult(s -> {
                        PaymentOrder lockedOrder = orderRepo.findByRazorpayOrderIdForUpdate(razorpayOrderId)
                                .orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Order disappeared"));
                        finalizePaidOrder(lockedOrder, razorpayPaymentId, null, "WEBHOOK");
                        PaymentWebhookEvent lockedEvt = webhookRepo.findByEventIdForUpdate(eventId).orElse(webhookEvent);
                        if (lockedEvt != null) {
                            lockedEvt.setStatus("PROCESSED");
                            lockedEvt.setErrorMessage(null);
                            lockedEvt.setProcessedAt(Instant.now());
                            webhookRepo.save(lockedEvt);
                        }
                    });
                } else {
                    finalizePaidOrder(order, razorpayPaymentId, null, "WEBHOOK");
                    webhookEvent.setStatus("PROCESSED");
                    webhookEvent.setErrorMessage(null);
                    webhookEvent.setProcessedAt(Instant.now());
                    webhookRepo.save(webhookEvent);
                }
            } else if ("payment.failed".equals(eventType)) {
                if (!"PAID".equals(order.getStatus())) {
                    String reason = paymentEntity.path("error_description").asString("Payment failed via webhook");
                    failureStateService.recordOrderFailure(order.getId(), razorpayPaymentId, null, "WEBHOOK", reason);
                }
                markWebhookEventProcessed(eventId, webhookEvent);
            } else {
                markWebhookEventProcessed(eventId, webhookEvent);
            }
        } catch (ResponseStatusException e) {
            if (webhookEvent == null || !"PROCESSED".equals(webhookEvent.getStatus())) {
                failureStateService.recordWebhookFailure(eventId, eventType, razorpayOrderId, razorpayPaymentId, rawBody, e.getReason());
            }
            throw e;
        } catch (Exception e) {
            failureStateService.recordWebhookFailure(eventId, eventType, razorpayOrderId, razorpayPaymentId, rawBody, e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Webhook processing failed");
        }
    }

    private void markWebhookEventProcessed(String eventId, PaymentWebhookEvent fallbackEvent) {
        if (txTemplate != null) {
            txTemplate.executeWithoutResult(s -> {
                PaymentWebhookEvent lockedEvt = webhookRepo.findByEventIdForUpdate(eventId).orElse(fallbackEvent);
                if (lockedEvt != null) {
                    lockedEvt.setStatus("PROCESSED");
                    lockedEvt.setErrorMessage(null);
                    lockedEvt.setProcessedAt(Instant.now());
                    webhookRepo.save(lockedEvt);
                }
            });
        } else if (fallbackEvent != null) {
            fallbackEvent.setStatus("PROCESSED");
            fallbackEvent.setErrorMessage(null);
            fallbackEvent.setProcessedAt(Instant.now());
            webhookRepo.save(fallbackEvent);
        }
    }

    private PaymentWebhookEvent claimOrLoadWebhookEvent(
            String eventId, String eventType, String orderId, String paymentId, String rawBody) {
        Optional<PaymentWebhookEvent> existingOpt = webhookRepo.findByEventIdForUpdate(eventId);
        if (existingOpt.isPresent()) {
            PaymentWebhookEvent existing = existingOpt.get();
            if (!"PROCESSED".equals(existing.getStatus())) {
                existing.setAttemptCount(existing.getAttemptCount() + 1);
                existing.setStatus("RECEIVED");
                existing.setErrorMessage(null);
                return webhookRepo.saveAndFlush(existing);
            }
            return existing;
        }

        try {
            return webhookRepo.saveAndFlush(PaymentWebhookEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .razorpayOrderId(orderId)
                    .razorpayPaymentId(paymentId)
                    .payload(rawBody)
                    .status("RECEIVED")
                    .attemptCount(1)
                    .receivedAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException concurrentInsert) {
            PaymentWebhookEvent existing = webhookRepo.findByEventIdForUpdate(eventId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Concurrent webhook delivery"));
            if (!"PROCESSED".equals(existing.getStatus())) {
                existing.setAttemptCount(existing.getAttemptCount() + 1);
                existing.setStatus("RECEIVED");
                existing.setErrorMessage(null);
                return webhookRepo.saveAndFlush(existing);
            }
            return existing;
        }
    }

    private void validateAmountCurrencyAndOrder(
            PaymentOrder order,
            String gatewayOrderId,
            long gatewayAmountPaise,
            String gatewayCurrency) {
        if (gatewayOrderId == null || !order.getRazorpayOrderId().equals(gatewayOrderId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment does not belong to the expected Razorpay order");
        }
        if (gatewayAmountPaise != order.getAmountPaise()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment amount mismatch: expected " + order.getAmountPaise() + " paise, got " + gatewayAmountPaise);
        }
        if (gatewayCurrency == null || !order.getCurrency().trim().equalsIgnoreCase(gatewayCurrency.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment currency mismatch: expected " + order.getCurrency().trim() + ", got " + gatewayCurrency);
        }
    }

    private void finalizePaidOrder(PaymentOrder order, String paymentId, String signature, String verifiedVia) {
        Optional<PaymentTransaction> existingTxOpt = txRepo.findByRazorpayPaymentId(paymentId);
        if (existingTxOpt.isPresent()) {
            PaymentTransaction existingTx = existingTxOpt.get();
            if (!existingTx.getPaymentOrderId().equals(order.getId())
                    || !existingTx.getRegistrationId().equals(order.getRegistrationId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment ID already bound to another order");
            }
            if (!"CAPTURED".equals(existingTx.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Existing payment transaction is not CAPTURED");
            }
            if (!"PAID".equals(order.getStatus())) {
                order.setStatus("PAID");
                orderRepo.save(order);
            }
            lookupRepo.markRegistrationConfirmed(order.getRegistrationId());
            issueTicketsForTeam(order.getRegistrationId(), existingTx.getId());
            return;
        }

        if ("PAID".equals(order.getStatus())) {
            PaymentTransaction capturedTx = txRepo.findByRegistrationIdOrderByCreatedAtDesc(order.getRegistrationId()).stream()
                    .filter(tx -> tx.getPaymentOrderId().equals(order.getId()) && "CAPTURED".equals(tx.getStatus()))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Order already paid with another payment"));
            lookupRepo.markRegistrationConfirmed(order.getRegistrationId());
            issueTicketsForTeam(order.getRegistrationId(), capturedTx.getId());
            return;
        }

        PaymentTransaction savedTx;
        try {
            savedTx = txRepo.saveAndFlush(PaymentTransaction.builder()
                    .paymentOrderId(order.getId())
                    .registrationId(order.getRegistrationId())
                    .razorpayPaymentId(paymentId)
                    .razorpayOrderId(order.getRazorpayOrderId())
                    .razorpaySignature(signature)
                    .amountPaise(order.getAmountPaise())
                    .currency(order.getCurrency().trim().toUpperCase())
                    .status("CAPTURED")
                    .verifiedVia(verifiedVia)
                    .createdAt(Instant.now())
                    .build());
        } catch (DataIntegrityViolationException concurrentTx) {
            PaymentTransaction concurrent = txRepo.findByRazorpayPaymentId(paymentId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Concurrent payment verification conflict"));
            if (!concurrent.getPaymentOrderId().equals(order.getId()) || !"CAPTURED".equals(concurrent.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment ID conflict during concurrent verification");
            }
            savedTx = concurrent;
        }

        order.setStatus("PAID");
        orderRepo.save(order);

        lookupRepo.markRegistrationConfirmed(order.getRegistrationId());
        issueTicketsForTeam(order.getRegistrationId(), savedTx.getId());
    }

    private void issueTicketsForTeam(UUID registrationId, UUID transactionId) {
        var ctx = lookupRepo.findRegistrationContext(registrationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found for ticket generation"));

        List<UUID> memberIds = lookupRepo.findTeamMemberStudentIds(ctx.teamId());
        for (UUID memberStudentId : memberIds) {
            var existingTicket = ticketRepo.findFirstByRegistrationIdAndStudentIdAndStatusIn(
                    registrationId, memberStudentId, List.of("ACTIVE", "CHECKED_IN")
            );
            if (existingTicket.isPresent()) {
                continue;
            }

            String ticketCode = generateUniqueTicketCode();
            int version = 1;
            String rawToken = buildOpaqueToken(ticketCode, memberStudentId, registrationId, version);
            String tokenHash = PaymentCryptoUtil.sha256Hex(rawToken);

            ticketRepo.save(QrTicket.builder()
                    .ticketCode(ticketCode)
                    .tokenHash(tokenHash)
                    .tokenVersion(version)
                    .registrationId(registrationId)
                    .hackathonId(ctx.hackathonId())
                    .studentId(memberStudentId)
                    .paymentTransactionId(transactionId)
                    .status("ACTIVE")
                    .createdAt(Instant.now())
                    .build());
        }
    }

    private String generateUniqueTicketCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("HT-");
            for (int i = 0; i < 8; i++) {
                sb.append(chars.charAt(SECURE_RANDOM.nextInt(chars.length())));
            }
            String candidate = sb.toString();
            if (ticketRepo.findByTicketCode(candidate).isEmpty()) {
                return candidate;
            }
        }
        return "HT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    @Transactional
    public StudentTicketResponse regenerateTicket(UUID ticketId, UUID studentId) {
        QrTicket existing = ticketRepo.findByIdForUpdate(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));

        if (!existing.getStudentId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only regenerate your own ticket");
        }

        if ("CHECKED_IN".equals(existing.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Checked-in tickets cannot be regenerated");
        }

        if (!"ACTIVE".equals(existing.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only ACTIVE tickets can be regenerated");
        }

        existing.setStatus("REVOKED");
        existing.setRevokedReason("Regenerated by student");
        ticketRepo.save(existing);

        int nextVersion = existing.getTokenVersion() + 1;
        String newCode = generateUniqueTicketCode();
        String newToken = buildOpaqueToken(newCode, studentId, existing.getRegistrationId(), nextVersion);
        String newHash = PaymentCryptoUtil.sha256Hex(newToken);

        QrTicket replacement = ticketRepo.save(QrTicket.builder()
                .ticketCode(newCode)
                .tokenHash(newHash)
                .tokenVersion(nextVersion)
                .registrationId(existing.getRegistrationId())
                .hackathonId(existing.getHackathonId())
                .studentId(studentId)
                .paymentTransactionId(existing.getPaymentTransactionId())
                .status("ACTIVE")
                .createdAt(Instant.now())
                .build());

        return toTicketResponse(replacement);
    }

    public TicketScanResponse scanAndValidateTicket(TicketScanRequest req, UUID validatorUserId, boolean checkIn) {
        if (txTemplate != null) {
            return txTemplate.execute(status -> executeScanAndValidateTicket(req, validatorUserId, checkIn));
        }
        return executeScanAndValidateTicket(req, validatorUserId, checkIn);
    }

    private TicketScanResponse executeScanAndValidateTicket(TicketScanRequest req, UUID validatorUserId, boolean checkIn) {
        Instant now = Instant.now();
        if (req == null || req.qrToken() == null || req.qrToken().isBlank()) {
            logValidation(null, null, validatorUserId, null, null,
                    null, req != null ? req.checkpointId() : null,
                    "INVALID_TOKEN", "Empty QR token submitted (hackathonId=" + (req != null ? req.hackathonId() : null) + ")", now);
            return new TicketScanResponse(false, "INVALID_TOKEN", null, null, null, null,
                    req != null ? req.hackathonId() : null, req != null ? req.checkpointId() : null,
                    validatorUserId, null, now, "QR token is required");
        }

        String rawToken = req.qrToken().trim();
        String tokenHash = PaymentCryptoUtil.sha256Hex(rawToken);

        Optional<QrTicket> ticketOpt = ticketRepo.findByTokenHashForUpdate(tokenHash);
        if (ticketOpt.isEmpty()) {
            logValidation(null, tokenHash, validatorUserId, null, null,
                    null, req.checkpointId(),
                    "INVALID_TOKEN", "No ticket matches submitted token hash (hackathonId=" + req.hackathonId() + ")", now);
            return new TicketScanResponse(false, "INVALID_TOKEN", null, null, null, null,
                    req.hackathonId(), req.checkpointId(), validatorUserId, null, now, "Invalid or unrecognized QR ticket");
        }

        QrTicket ticket = ticketOpt.get();

        String expectedToken = buildOpaqueToken(
                ticket.getTicketCode(),
                ticket.getStudentId(),
                ticket.getRegistrationId(),
                ticket.getTokenVersion()
        );
        if (!PaymentCryptoUtil.constantTimeEquals(expectedToken, rawToken)) {
            logValidation(ticket.getId(), tokenHash, validatorUserId, ticket.getStudentId(), ticket.getStudentId(),
                    ticket.getHackathonId(), req.checkpointId(), "INVALID_TOKEN", "HMAC signature mismatch", now);
            return new TicketScanResponse(false, "INVALID_TOKEN", ticket.getId(), ticket.getTicketCode(),
                    ticket.getStudentId(), ticket.getRegistrationId(), ticket.getHackathonId(),
                    req.checkpointId(), validatorUserId, ticket.getCheckedInAt(), now, "Invalid QR token signature");
        }

        if (req.hackathonId() != null && !req.hackathonId().equals(ticket.getHackathonId())) {
            logValidation(ticket.getId(), tokenHash, validatorUserId, ticket.getStudentId(), ticket.getStudentId(),
                    ticket.getHackathonId(), req.checkpointId(), "INVALID_TOKEN", "Ticket belongs to a different hackathon", now);
            return new TicketScanResponse(false, "INVALID_TOKEN", ticket.getId(), ticket.getTicketCode(),
                    ticket.getStudentId(), ticket.getRegistrationId(), ticket.getHackathonId(),
                    req.checkpointId(), validatorUserId, ticket.getCheckedInAt(), now, "Ticket is not valid for this hackathon");
        }

        // Validate checkpoint existence, hackathon ownership, ACTIVE status, and active time window
        if (attendancePort != null && (checkIn || req.checkpointId() != null)) {
            CheckpointValidationOutcome cpOutcome = attendancePort.validateCheckpoint(
                    req.checkpointId(), ticket.getHackathonId(), now
            );
            if (!cpOutcome.valid()) {
                logValidation(ticket.getId(), tokenHash, validatorUserId, ticket.getStudentId(), ticket.getStudentId(),
                        ticket.getHackathonId(), req.checkpointId(), cpOutcome.code(), cpOutcome.message(), now);
                return new TicketScanResponse(false, cpOutcome.code(), ticket.getId(), ticket.getTicketCode(),
                        ticket.getStudentId(), ticket.getRegistrationId(), ticket.getHackathonId(),
                        req.checkpointId(), validatorUserId, ticket.getCheckedInAt(), now, cpOutcome.message());
            }
        } else if (checkIn && req.checkpointId() == null) {
            logValidation(ticket.getId(), tokenHash, validatorUserId, ticket.getStudentId(), ticket.getStudentId(),
                    ticket.getHackathonId(), null, "INVALID_CHECKPOINT", "checkpointId is required for check-in", now);
            return new TicketScanResponse(false, "INVALID_CHECKPOINT", ticket.getId(), ticket.getTicketCode(),
                    ticket.getStudentId(), ticket.getRegistrationId(), ticket.getHackathonId(),
                    null, validatorUserId, ticket.getCheckedInAt(), now, "checkpointId is required for check-in");
        }

        PaymentTransaction tx = txRepo.findById(ticket.getPaymentTransactionId()).orElse(null);
        var regCtxOpt = lookupRepo.findRegistrationContext(ticket.getRegistrationId());
        if (tx == null || !"CAPTURED".equals(tx.getStatus())
                || !tx.getRegistrationId().equals(ticket.getRegistrationId())
                || regCtxOpt.isEmpty()
                || !"CONFIRMED".equals(regCtxOpt.get().registrationStatus())
                || !lookupRepo.isStudentInRegistrationTeam(ticket.getRegistrationId(), ticket.getStudentId())) {
            logValidation(ticket.getId(), tokenHash, validatorUserId, ticket.getStudentId(), ticket.getStudentId(),
                    ticket.getHackathonId(), req.checkpointId(), "PAYMENT_NOT_CONFIRMED", "Payment or registration not confirmed", now);
            return new TicketScanResponse(false, "PAYMENT_NOT_CONFIRMED", ticket.getId(), ticket.getTicketCode(),
                    ticket.getStudentId(), ticket.getRegistrationId(), ticket.getHackathonId(),
                    req.checkpointId(), validatorUserId, ticket.getCheckedInAt(), now, "Payment or registration is not confirmed");
        }

        // Strict ACTIVE status requirement: explicitly reject CHECKED_IN, REVOKED, EXPIRED, INACTIVE, FAILED, or any other status
        String currentStatus = ticket.getStatus();
        if (!"ACTIVE".equals(currentStatus)) {
            String resultCode;
            String rejectMsg;
            if ("CHECKED_IN".equals(currentStatus)) {
                resultCode = "ALREADY_CHECKED_IN";
                rejectMsg = "Ticket has already been checked in";
            } else if ("REVOKED".equals(currentStatus)) {
                resultCode = "TICKET_REVOKED";
                rejectMsg = "Ticket has been revoked";
            } else if ("EXPIRED".equals(currentStatus)) {
                resultCode = "TICKET_EXPIRED";
                rejectMsg = "Ticket has expired";
            } else if ("INACTIVE".equals(currentStatus)) {
                resultCode = "TICKET_INACTIVE";
                rejectMsg = "Ticket is inactive";
            } else if ("FAILED".equals(currentStatus)) {
                resultCode = "TICKET_FAILED";
                rejectMsg = "Ticket is in FAILED state";
            } else {
                resultCode = "INVALID_TICKET_STATUS";
                rejectMsg = "Ticket status '" + currentStatus + "' is not ACTIVE";
            }

            logValidation(ticket.getId(), tokenHash, validatorUserId, ticket.getStudentId(), ticket.getStudentId(),
                    ticket.getHackathonId(), req.checkpointId(), resultCode, rejectMsg, now);
            return new TicketScanResponse(false, resultCode, ticket.getId(), ticket.getTicketCode(),
                    ticket.getStudentId(), ticket.getRegistrationId(), ticket.getHackathonId(),
                    req.checkpointId(), validatorUserId, ticket.getCheckedInAt(), now, rejectMsg);
        }

        if (checkIn) {
            ticket.setStatus("CHECKED_IN");
            ticket.setCheckedInAt(now);
            ticketRepo.saveAndFlush(ticket);

            if (attendancePort != null) {
                attendancePort.recordQrCheckIn(new QrAttendanceCheckInCommand(
                        ticket.getId(),
                        ticket.getTicketCode(),
                        ticket.getStudentId(),
                        ticket.getRegistrationId(),
                        ticket.getHackathonId(),
                        req.checkpointId(),
                        "QR_CHECK_IN",
                        now,
                        "VERIFIED",
                        validatorUserId
                ));
            }

            logValidation(ticket.getId(), tokenHash, validatorUserId, ticket.getStudentId(), ticket.getStudentId(),
                    ticket.getHackathonId(), req.checkpointId(), "VALID", "Checked in successfully", now);
            return new TicketScanResponse(true, "VALID", ticket.getId(), ticket.getTicketCode(),
                    ticket.getStudentId(), ticket.getRegistrationId(), ticket.getHackathonId(),
                    req.checkpointId(), validatorUserId, now, now, "Ticket verified and checked in");
        }

        logValidation(ticket.getId(), tokenHash, validatorUserId, ticket.getStudentId(), ticket.getStudentId(),
                ticket.getHackathonId(), req.checkpointId(), "VALID", "Dry-run validation passed", now);
        return new TicketScanResponse(true, "VALID", ticket.getId(), ticket.getTicketCode(),
                ticket.getStudentId(), ticket.getRegistrationId(), ticket.getHackathonId(),
                req.checkpointId(), validatorUserId, null, now, "Ticket is valid for entry");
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
                o.getCurrency().trim(),
                o.getStatus(),
                o.getCreatedAt()
        );
    }

    private void logValidation(
            UUID ticketId,
            String hash,
            UUID validatorId,
            UUID authStudentId,
            UUID studentId,
            UUID hackathonId,
            UUID checkpointId,
            String result,
            String notes,
            Instant validatedAt) {
        validationLogRepo.save(TicketValidationLog.builder()
                .ticketId(ticketId)
                .submittedTokenHash(hash)
                .validatorUserId(validatorId)
                .authenticatedStudentId(authStudentId)
                .studentId(studentId)
                .hackathonId(hackathonId)
                .checkpointId(checkpointId)
                .validationResult(result)
                .notes(notes)
                .validatedAt(validatedAt)
                .build());
    }
}