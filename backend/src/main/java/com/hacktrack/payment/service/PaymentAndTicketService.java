package com.hacktrack.payment.service;

import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.entity.*;
import com.hacktrack.payment.repository.*;
import com.hacktrack.payment.util.PaymentCryptoUtil;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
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
            ObjectMapper objectMapper) {
        this.orderRepo = orderRepo;
        this.txRepo = txRepo;
        this.webhookRepo = webhookRepo;
        this.ticketRepo = ticketRepo;
        this.validationLogRepo = validationLogRepo;
        this.lookupRepo = lookupRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CreateOrderResponse createOrder(UUID registrationId, UUID studentId) {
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

        String currency = ctx.currency();
        String receipt = "rcpt_" + registrationId.toString().substring(0, 8) + "_" + System.currentTimeMillis();

        try {
            RazorpayClient client = new RazorpayClient(razorpayKeyId, razorpayKeySecret);
            JSONObject req = new JSONObject();
            req.put("amount", amountPaise);
            req.put("currency", currency);
            req.put("receipt", receipt);
            req.put("notes", new JSONObject().put("registration_id", registrationId.toString()));

            Order rzpOrder = client.orders.create(req);
            String razorpayOrderId = rzpOrder.get("id");

            PaymentOrder saved = orderRepo.save(PaymentOrder.builder()
                    .registrationId(registrationId)
                    .initiatedByStudentId(studentId)
                    .razorpayOrderId(razorpayOrderId)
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
                    razorpayOrderId,
                    amountPaise,
                    currency,
                    registrationId
            );
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to create Razorpay order");
        }
    }

    @Transactional
    public PaymentDetailsResponse verifyPayment(VerifyPaymentRequest req, UUID studentId) {
        PaymentOrder order = orderRepo.findByRazorpayOrderId(req.razorpayOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment order not found"));

        if (!order.getInitiatedByStudentId().equals(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the initiating team leader can verify this order");
        }

        if ("PAID".equals(order.getStatus())) {
            return toPaymentDetails(order, req.razorpayPaymentId());
        }

        String expectedSig = PaymentCryptoUtil.hmacSha256Hex(
                req.razorpayOrderId() + "|" + req.razorpayPaymentId(),
                razorpayKeySecret
        );

        if (!PaymentCryptoUtil.constantTimeEquals(expectedSig, req.razorpaySignature())) {
            order.setStatus("FAILED");
            orderRepo.save(order);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment signature verification failed");
        }

        finalizePaidOrder(order, req.razorpayPaymentId(), req.razorpaySignature(), "FRONTEND_VERIFY");
        return toPaymentDetails(order, req.razorpayPaymentId());
    }

    @Transactional
    public void processWebhook(String rawBody, String signature, String eventId) {
        if (signature == null || eventId == null) {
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

        webhookRepo.save(PaymentWebhookEvent.builder()
                .eventId(eventId)
                .eventType(eventType)
                .razorpayOrderId(razorpayOrderId)
                .razorpayPaymentId(razorpayPaymentId)
                .payload(rawBody)
                .processedAt(Instant.now())
                .build());

        PaymentOrder order = orderRepo.findByRazorpayOrderId(razorpayOrderId).orElse(null);
        if (order == null) return;

        if ("payment.captured".equals(eventType) && !"PAID".equals(order.getStatus())) {
            finalizePaidOrder(order, razorpayPaymentId, null, "WEBHOOK");
        } else if ("payment.failed".equals(eventType) && !"PAID".equals(order.getStatus())) {
            order.setStatus("FAILED");
            orderRepo.save(order);
        }
    }

    private void finalizePaidOrder(PaymentOrder order, String razorpayPaymentId, String signature, String source) {
        PaymentTransaction tx = txRepo.findByRazorpayPaymentId(razorpayPaymentId).orElseGet(() ->
                txRepo.save(PaymentTransaction.builder()
                        .paymentOrderId(order.getId())
                        .registrationId(order.getRegistrationId())
                        .razorpayPaymentId(razorpayPaymentId)
                        .razorpayOrderId(order.getRazorpayOrderId())
                        .razorpaySignature(signature)
                        .amountPaise(order.getAmountPaise())
                        .currency(order.getCurrency())
                        .status("CAPTURED")
                        .verifiedVia(source)
                        .createdAt(Instant.now())
                        .build())
        );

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