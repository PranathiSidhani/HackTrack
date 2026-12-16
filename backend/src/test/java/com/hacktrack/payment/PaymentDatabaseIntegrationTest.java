package com.hacktrack.payment;

import com.hacktrack.payment.dto.PaymentTicketDtos.TicketScanRequest;
import com.hacktrack.payment.dto.PaymentTicketDtos.VerifyPaymentRequest;
import com.hacktrack.payment.entity.PaymentOrder;
import com.hacktrack.payment.entity.PaymentWebhookEvent;
import com.hacktrack.payment.entity.QrTicket;
import com.hacktrack.payment.integration.TicketAttendanceIntegrationPort;
import com.hacktrack.payment.integration.TicketAttendanceIntegrationPort.CheckpointValidationOutcome;
import com.hacktrack.payment.repository.PaymentOrderRepository;
import com.hacktrack.payment.repository.PaymentTransactionRepository;
import com.hacktrack.payment.repository.PaymentWebhookEventRepository;
import com.hacktrack.payment.repository.QrTicketRepository;
import com.hacktrack.payment.service.PaymentAndTicketService;
import com.hacktrack.payment.util.PaymentCryptoUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL}")
class PaymentDatabaseIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate txTemplate;

    @Autowired
    private PaymentOrderRepository paymentOrderRepository;

    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;

    @Autowired
    private PaymentWebhookEventRepository paymentWebhookEventRepository;

    @Autowired
    private QrTicketRepository qrTicketRepository;

    @Autowired
    private PaymentAndTicketService paymentAndTicketService;

    @Autowired
    private TicketAttendanceIntegrationPort defaultAttendancePort;

    @Value("${razorpay.webhook.secret}")
    private String webhookSecret;

    private static final class SeededFixture {
        final UUID collegeId = UUID.randomUUID();
        final UUID leaderUserId = UUID.randomUUID();
        final UUID memberUserId = UUID.randomUUID();
        final UUID leaderStudentId = UUID.randomUUID();
        final UUID memberStudentId = UUID.randomUUID();
        final UUID hackathonId = UUID.randomUUID();
        final UUID teamId = UUID.randomUUID();
        final UUID registrationId = UUID.randomUUID();
        final List<UUID> teamMemberRowIds = new ArrayList<>();
        final List<UUID> trackedOrderIds = new ArrayList<>();
        final List<String> trackedWebhookEventIds = new ArrayList<>();
    }

    private SeededFixture seedValidRegistrationFixture() {
        SeededFixture f = new SeededFixture();
        txTemplate.executeWithoutResult(status -> {
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            Timestamp now = Timestamp.from(Instant.now());

            jdbc.update("""
                    INSERT INTO colleges (id, name, city, state, country, email, verification_status, created_at, updated_at)
                    VALUES (?, ?, 'Hyderabad', 'Telangana', 'India', ?, 'VERIFIED', ?, ?)
                    """, f.collegeId, "Test College " + suffix, "college_" + suffix + "@example.invalid", now, now);

            jdbc.update("""
                    INSERT INTO users (id, full_name, email, password_hash, is_active, is_email_verified, created_at, updated_at)
                    VALUES (?, 'Leader User', ?, '$2a$12$dummyhashdummyhashdummyhashdummyhashdummyhashdummyha', true, true, ?, ?)
                    """, f.leaderUserId, "leader_" + suffix + "@example.invalid", now, now);

            jdbc.update("""
                    INSERT INTO users (id, full_name, email, password_hash, is_active, is_email_verified, created_at, updated_at)
                    VALUES (?, 'Member User', ?, '$2a$12$dummyhashdummyhashdummyhashdummyhashdummyhashdummyha', true, true, ?, ?)
                    """, f.memberUserId, "member_" + suffix + "@example.invalid", now, now);

            jdbc.update("""
                    INSERT INTO students (id, user_id, college_id, roll_number, course, graduation_year, verification_status, created_at, updated_at)
                    VALUES (?, ?, ?, ?, 'B.Tech CSE', 2027, 'VERIFIED', ?, ?)
                    """, f.leaderStudentId, f.leaderUserId, f.collegeId, "ROLL_L_" + suffix, now, now);

            jdbc.update("""
                    INSERT INTO students (id, user_id, college_id, roll_number, course, graduation_year, verification_status, created_at, updated_at)
                    VALUES (?, ?, ?, ?, 'B.Tech CSE', 2027, 'VERIFIED', ?, ?)
                    """, f.memberStudentId, f.memberUserId, f.collegeId, "ROLL_M_" + suffix, now, now);

            jdbc.update("""
                    INSERT INTO hackathons (
                        id, created_by, title, description, mode,
                        registration_start, registration_deadline, start_date, end_date,
                        registration_fee, currency, min_team_size, max_team_size, status, created_at, updated_at
                    ) VALUES (
                        ?, ?, ?, 'Integration test hackathon', 'OFFLINE',
                        ?, ?, ?, ?,
                        ?, 'INR', 1, 4, 'PUBLISHED', ?, ?
                    )
                    """,
                    f.hackathonId,
                    f.leaderUserId,
                    "HackTrack PG Test " + suffix,
                    Timestamp.from(now.toInstant().minus(1, ChronoUnit.DAYS)),
                    Timestamp.from(now.toInstant().plus(5, ChronoUnit.DAYS)),
                    Timestamp.from(now.toInstant().plus(6, ChronoUnit.DAYS)),
                    Timestamp.from(now.toInstant().plus(8, ChronoUnit.DAYS)),
                    BigDecimal.valueOf(500.00),
                    now,
                    now
            );

            jdbc.update("""
                    INSERT INTO teams (id, hackathon_id, team_name, leader_student_id, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, f.teamId, f.hackathonId, "Team " + suffix, f.leaderStudentId, now, now);

            UUID tm1 = UUID.randomUUID();
            UUID tm2 = UUID.randomUUID();
            f.teamMemberRowIds.add(tm1);
            f.teamMemberRowIds.add(tm2);

            jdbc.update("""
                    INSERT INTO team_members (id, team_id, hackathon_id, student_id, member_role, joined_at)
                    VALUES (?, ?, ?, ?, 'LEADER', ?)
                    """, tm1, f.teamId, f.hackathonId, f.leaderStudentId, now);

            jdbc.update("""
                    INSERT INTO team_members (id, team_id, hackathon_id, student_id, member_role, joined_at)
                    VALUES (?, ?, ?, ?, 'MEMBER', ?)
                    """, tm2, f.teamId, f.hackathonId, f.memberStudentId, now);

            jdbc.update("""
                    INSERT INTO registrations (id, hackathon_id, team_id, submitted_by_student_id, status, registered_at, updated_at)
                    VALUES (?, ?, ?, ?, 'PENDING_PAYMENT', ?, ?)
                    """, f.registrationId, f.hackathonId, f.teamId, f.leaderStudentId, now, now);
        });
        return f;
    }

    private void cleanupFixture(SeededFixture f) {
        txTemplate.executeWithoutResult(status -> {
            jdbc.update("DELETE FROM ticket_validation_logs WHERE hackathon_id = ? OR ticket_id IN (SELECT id FROM qr_tickets WHERE registration_id = ?)",
                    f.hackathonId, f.registrationId);
            jdbc.update("DELETE FROM qr_tickets WHERE registration_id = ?", f.registrationId);

            for (String evtId : f.trackedWebhookEventIds) {
                jdbc.update("DELETE FROM payment_webhook_events WHERE event_id = ?", evtId);
            }

            jdbc.update("DELETE FROM payment_transactions WHERE registration_id = ?", f.registrationId);
            jdbc.update("DELETE FROM payment_orders WHERE registration_id = ?", f.registrationId);

            jdbc.update("DELETE FROM registrations WHERE id = ?", f.registrationId);
            for (UUID tmId : f.teamMemberRowIds) {
                jdbc.update("DELETE FROM team_members WHERE id = ?", tmId);
            }
            jdbc.update("DELETE FROM teams WHERE id = ?", f.teamId);
            jdbc.update("DELETE FROM hackathons WHERE id = ?", f.hackathonId);

            jdbc.update("DELETE FROM students WHERE id IN (?, ?)", f.leaderStudentId, f.memberStudentId);
            jdbc.update("DELETE FROM users WHERE id IN (?, ?)", f.leaderUserId, f.memberUserId);
            jdbc.update("DELETE FROM colleges WHERE id = ?", f.collegeId);
        });
    }

    @Test
    void enforcesChar3CurrencyAndPartialUniqueActiveOrderInPostgres() {
        SeededFixture f = seedValidRegistrationFixture();
        try {
            String rzpOrderId = "order_pg_" + UUID.randomUUID().toString().substring(0, 12);

            PaymentOrder savedOrder = paymentOrderRepository.saveAndFlush(
                    PaymentOrder.builder()
                            .registrationId(f.registrationId)
                            .initiatedByStudentId(f.leaderStudentId)
                            .razorpayOrderId(rzpOrderId)
                            .amountPaise(50000L)
                            .currency("INR")
                            .status("CREATED")
                            .receipt("rcpt_" + UUID.randomUUID().toString().substring(0, 12))
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build()
            );
            f.trackedOrderIds.add(savedOrder.getId());

            assertThat(savedOrder.getId()).isNotNull();
            assertThat(savedOrder.getCurrency().trim()).isEqualTo("INR");

            assertThrows(DataIntegrityViolationException.class, () ->
                    paymentOrderRepository.saveAndFlush(
                            PaymentOrder.builder()
                                    .registrationId(f.registrationId)
                                    .initiatedByStudentId(f.leaderStudentId)
                                    .razorpayOrderId("order_pg_dup_" + UUID.randomUUID().toString().substring(0, 8))
                                    .amountPaise(50000L)
                                    .currency("INR")
                                    .status("CREATED")
                                    .receipt("rcpt_dup_" + UUID.randomUUID().toString().substring(0, 8))
                                    .createdAt(Instant.now())
                                    .updatedAt(Instant.now())
                                    .build()
                    )
            );
        } finally {
            cleanupFixture(f);
        }
    }

    @Test
    void invalidSignatureDoesNotPoisonOrderAndWebhookRecoveryPlusAtomicCheckInWorkInPostgres() {
        SeededFixture f = seedValidRegistrationFixture();
        try {
            String rzpOrderId = "order_recover_" + UUID.randomUUID().toString().substring(0, 10);
            String rzpPayId = "pay_recover_" + UUID.randomUUID().toString().substring(0, 10);

            PaymentOrder order = paymentOrderRepository.saveAndFlush(
                    PaymentOrder.builder()
                            .registrationId(f.registrationId)
                            .initiatedByStudentId(f.leaderStudentId)
                            .razorpayOrderId(rzpOrderId)
                            .amountPaise(50000L)
                            .currency("INR")
                            .status("CREATED")
                            .receipt("rcpt_rec_" + UUID.randomUUID().toString().substring(0, 10))
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build()
            );
            f.trackedOrderIds.add(order.getId());

            ResponseStatusException verifyEx = assertThrows(ResponseStatusException.class, () ->
                    paymentAndTicketService.verifyPayment(
                            new VerifyPaymentRequest(rzpOrderId, rzpPayId, "tampered_signature"),
                            f.leaderStudentId
                    )
            );
            assertThat(verifyEx.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

            PaymentOrder afterTamper = paymentOrderRepository.findById(order.getId()).orElseThrow();
            assertThat(afterTamper.getStatus()).isEqualTo("CREATED");
            assertThat(paymentTransactionRepository.findByRazorpayPaymentId(rzpPayId)).isEmpty();

            String missingOrderId = "order_delayed_" + UUID.randomUUID().toString().substring(0, 8);
            String delayedPayId = "pay_delayed_" + UUID.randomUUID().toString().substring(0, 8);
            String delayedEventId = "evt_delayed_" + UUID.randomUUID().toString().substring(0, 8);
            f.trackedWebhookEventIds.add(delayedEventId);

            String delayedBody = """
                    {"event":"payment.captured","payload":{"payment":{"entity":{"id":"%s","order_id":"%s","amount":50000,"currency":"INR","status":"captured"}}}}
                    """.formatted(delayedPayId, missingOrderId);
            String delayedSig = PaymentCryptoUtil.hmacSha256Hex(delayedBody, webhookSecret);

            ResponseStatusException missingEx = assertThrows(ResponseStatusException.class, () ->
                    paymentAndTicketService.processWebhook(delayedBody, delayedSig, delayedEventId)
            );
            assertThat(missingEx.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

            PaymentWebhookEvent failedEvent = paymentWebhookEventRepository.findByEventId(delayedEventId).orElseThrow();
            assertThat(failedEvent.getStatus()).isEqualTo("FAILED");

            String recoveryEventId = "evt_ok_" + UUID.randomUUID().toString().substring(0, 8);
            f.trackedWebhookEventIds.add(recoveryEventId);
            String recoveryBody = """
                    {"event":"payment.captured","payload":{"payment":{"entity":{"id":"%s","order_id":"%s","amount":50000,"currency":"INR","status":"captured"}}}}
                    """.formatted(rzpPayId, rzpOrderId);
            String recoverySig = PaymentCryptoUtil.hmacSha256Hex(recoveryBody, webhookSecret);

            paymentAndTicketService.processWebhook(recoveryBody, recoverySig, recoveryEventId);

            PaymentWebhookEvent processedEvent = paymentWebhookEventRepository.findByEventId(recoveryEventId).orElseThrow();
            assertThat(processedEvent.getStatus()).isEqualTo("PROCESSED");

            var issuedTickets = qrTicketRepository.findByRegistrationIdOrderByCreatedAtAsc(f.registrationId);
            assertThat(issuedTickets).hasSize(2);

            QrTicket leaderTicket = issuedTickets.stream()
                    .filter(t -> t.getStudentId().equals(f.leaderStudentId))
                    .findFirst()
                    .orElseThrow();
            String opaqueToken = paymentAndTicketService.buildOpaqueToken(
                    leaderTicket.getTicketCode(), leaderTicket.getStudentId(), f.registrationId, leaderTicket.getTokenVersion()
            );

            paymentAndTicketService.setAttendancePort(new TicketAttendanceIntegrationPort() {
                @Override
                public CheckpointValidationOutcome validateCheckpoint(UUID checkpointId, UUID hackathonId, Instant now) {
                    return CheckpointValidationOutcome.ok();
                }

                @Override
                public void recordQrCheckIn(QrAttendanceCheckInCommand command) {
                    throw new IllegalStateException("Simulated Member 4 Attendance persistence failure");
                }
            });

            try {
                assertThrows(IllegalStateException.class, () ->
                        paymentAndTicketService.scanAndValidateTicket(
                                new TicketScanRequest(opaqueToken, f.hackathonId, UUID.randomUUID()),
                                f.leaderUserId,
                                true
                        )
                );

                QrTicket afterRollback = qrTicketRepository.findById(leaderTicket.getId()).orElseThrow();
                assertThat(afterRollback.getStatus()).isEqualTo("ACTIVE");
                assertThat(afterRollback.getCheckedInAt()).isNull();
            } finally {
                paymentAndTicketService.setAttendancePort(defaultAttendancePort);
            }

            var scanRes = paymentAndTicketService.scanAndValidateTicket(
                    new TicketScanRequest(opaqueToken, f.hackathonId, UUID.randomUUID()),
                    f.leaderUserId,
                    true
            );
            assertThat(scanRes.valid()).isTrue();
            assertThat(scanRes.result()).isEqualTo("VALID");
            assertThat(qrTicketRepository.findById(leaderTicket.getId()).orElseThrow().getStatus()).isEqualTo("CHECKED_IN");
        } finally {
            cleanupFixture(f);
        }
    }
}