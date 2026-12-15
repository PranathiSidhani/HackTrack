package com.hacktrack.payment;

import com.hacktrack.payment.dto.PaymentTicketDtos.TicketScanRequest;
import com.hacktrack.payment.dto.PaymentTicketDtos.VerifyPaymentRequest;
import com.hacktrack.payment.entity.PaymentOrder;
import com.hacktrack.payment.entity.PaymentTransaction;
import com.hacktrack.payment.entity.PaymentWebhookEvent;
import com.hacktrack.payment.entity.QrTicket;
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

    @Value("${razorpay.webhook.secret}")
    private String webhookSecret;

    private record SeededRegistration(
            UUID leaderUserId,
            UUID memberUserId,
            UUID leaderStudentId,
            UUID memberStudentId,
            UUID hackathonId,
            UUID teamId,
            UUID registrationId
    ) {}

    private SeededRegistration seedValidRegistrationFixture() {
        return txTemplate.execute(status -> {
            UUID collegeId = UUID.randomUUID();
            UUID leaderUserId = UUID.randomUUID();
            UUID memberUserId = UUID.randomUUID();
            UUID leaderStudentId = UUID.randomUUID();
            UUID memberStudentId = UUID.randomUUID();
            UUID hackathonId = UUID.randomUUID();
            UUID teamId = UUID.randomUUID();
            UUID registrationId = UUID.randomUUID();

            String suffix = UUID.randomUUID().toString().substring(0, 8);
            Timestamp now = Timestamp.from(Instant.now());

            jdbc.update("""
                    INSERT INTO colleges (id, name, city, state, country, email, verification_status, created_at, updated_at)
                    VALUES (?, ?, 'Hyderabad', 'Telangana', 'India', ?, 'VERIFIED', ?, ?)
                    """, collegeId, "Test College " + suffix, "college_" + suffix + "@example.invalid", now, now);

            jdbc.update("""
                    INSERT INTO users (id, full_name, email, password_hash, is_active, is_email_verified, created_at, updated_at)
                    VALUES (?, 'Leader User', ?, '$2a$12$dummyhashdummyhashdummyhashdummyhashdummyhashdummyha', true, true, ?, ?)
                    """, leaderUserId, "leader_" + suffix + "@example.invalid", now, now);

            jdbc.update("""
                    INSERT INTO users (id, full_name, email, password_hash, is_active, is_email_verified, created_at, updated_at)
                    VALUES (?, 'Member User', ?, '$2a$12$dummyhashdummyhashdummyhashdummyhashdummyhashdummyha', true, true, ?, ?)
                    """, memberUserId, "member_" + suffix + "@example.invalid", now, now);

            jdbc.update("""
                    INSERT INTO students (id, user_id, college_id, roll_number, course, graduation_year, verification_status, created_at, updated_at)
                    VALUES (?, ?, ?, ?, 'B.Tech CSE', 2027, 'VERIFIED', ?, ?)
                    """, leaderStudentId, leaderUserId, collegeId, "ROLL_L_" + suffix, now, now);

            jdbc.update("""
                    INSERT INTO students (id, user_id, college_id, roll_number, course, graduation_year, verification_status, created_at, updated_at)
                    VALUES (?, ?, ?, ?, 'B.Tech CSE', 2027, 'VERIFIED', ?, ?)
                    """, memberStudentId, memberUserId, collegeId, "ROLL_M_" + suffix, now, now);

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
                    hackathonId,
                    leaderUserId,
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
                    """, teamId, hackathonId, "Team " + suffix, leaderStudentId, now, now);

            jdbc.update("""
                    INSERT INTO team_members (id, team_id, hackathon_id, student_id, member_role, joined_at)
                    VALUES (?, ?, ?, ?, 'LEADER', ?)
                    """, UUID.randomUUID(), teamId, hackathonId, leaderStudentId, now);

            jdbc.update("""
                    INSERT INTO team_members (id, team_id, hackathon_id, student_id, member_role, joined_at)
                    VALUES (?, ?, ?, ?, 'MEMBER', ?)
                    """, UUID.randomUUID(), teamId, hackathonId, memberStudentId, now);

            jdbc.update("""
                    INSERT INTO registrations (id, hackathon_id, team_id, submitted_by_student_id, status, registered_at, updated_at)
                    VALUES (?, ?, ?, ?, 'PENDING_PAYMENT', ?, ?)
                    """, registrationId, hackathonId, teamId, leaderStudentId, now, now);

            return new SeededRegistration(leaderUserId, memberUserId, leaderStudentId, memberStudentId, hackathonId, teamId, registrationId);
        });
    }

    private void cleanupFixture(SeededRegistration seed) {
        txTemplate.executeWithoutResult(status -> {
            jdbc.update("DELETE FROM ticket_validation_logs WHERE hackathon_id IN (SELECT id FROM hackathons WHERE title LIKE 'HackTrack PG Test %')");
            jdbc.update("DELETE FROM qr_tickets WHERE registration_id IN (SELECT id FROM registrations WHERE hackathon_id IN (SELECT id FROM hackathons WHERE title LIKE 'HackTrack PG Test %'))");
            jdbc.update("DELETE FROM payment_webhook_events WHERE razorpay_order_id LIKE 'order_%'");
            jdbc.update("DELETE FROM payment_transactions WHERE registration_id IN (SELECT id FROM registrations WHERE hackathon_id IN (SELECT id FROM hackathons WHERE title LIKE 'HackTrack PG Test %'))");
            jdbc.update("DELETE FROM payment_orders WHERE registration_id IN (SELECT id FROM registrations WHERE hackathon_id IN (SELECT id FROM hackathons WHERE title LIKE 'HackTrack PG Test %'))");
            jdbc.update("DELETE FROM registrations WHERE hackathon_id IN (SELECT id FROM hackathons WHERE title LIKE 'HackTrack PG Test %')");
            jdbc.update("DELETE FROM team_members WHERE hackathon_id IN (SELECT id FROM hackathons WHERE title LIKE 'HackTrack PG Test %')");
            jdbc.update("DELETE FROM teams WHERE hackathon_id IN (SELECT id FROM hackathons WHERE title LIKE 'HackTrack PG Test %')");
            jdbc.update("DELETE FROM hackathons WHERE title LIKE 'HackTrack PG Test %'");
            jdbc.update("DELETE FROM students WHERE user_id IN (SELECT id FROM users WHERE email LIKE '%@example.invalid')");
            jdbc.update("DELETE FROM users WHERE email LIKE '%@example.invalid'");
            jdbc.update("DELETE FROM colleges WHERE email LIKE 'college_%@example.invalid'");
        });
    }
    @Test
    void enforcesChar3CurrencyAndPartialUniqueActiveOrderInPostgres() {
        SeededRegistration seed = seedValidRegistrationFixture();
        try {
            String rzpOrderId = "order_pg_" + UUID.randomUUID().toString().substring(0, 12);

            PaymentOrder savedOrder = paymentOrderRepository.saveAndFlush(
                    PaymentOrder.builder()
                            .registrationId(seed.registrationId())
                            .initiatedByStudentId(seed.leaderStudentId())
                            .razorpayOrderId(rzpOrderId)
                            .amountPaise(50000L)
                            .currency("INR")
                            .status("CREATED")
                            .receipt("rcpt_" + UUID.randomUUID().toString().substring(0, 12))
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build()
            );

            assertThat(savedOrder.getId()).isNotNull();
            assertThat(savedOrder.getCurrency().trim()).isEqualTo("INR");

            assertThrows(DataIntegrityViolationException.class, () ->
                    paymentOrderRepository.saveAndFlush(
                            PaymentOrder.builder()
                                    .registrationId(seed.registrationId())
                                    .initiatedByStudentId(seed.leaderStudentId())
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
            cleanupFixture(seed);
        }
    }

    @Test
    void persistsFailedOrderStateOnInvalidSignatureAndSupportsWebhookRetryInPostgres() {
        SeededRegistration seed = seedValidRegistrationFixture();
        try {
            String rzpOrderId = "order_fail_" + UUID.randomUUID().toString().substring(0, 10);
            String rzpPayId = "pay_fail_" + UUID.randomUUID().toString().substring(0, 10);

            PaymentOrder order = paymentOrderRepository.saveAndFlush(
                    PaymentOrder.builder()
                            .registrationId(seed.registrationId())
                            .initiatedByStudentId(seed.leaderStudentId())
                            .razorpayOrderId(rzpOrderId)
                            .amountPaise(50000L)
                            .currency("INR")
                            .status("CREATED")
                            .receipt("rcpt_fail_" + UUID.randomUUID().toString().substring(0, 10))
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build()
            );

            ResponseStatusException verifyEx = assertThrows(ResponseStatusException.class, () ->
                    paymentAndTicketService.verifyPayment(
                            new VerifyPaymentRequest(rzpOrderId, rzpPayId, "tampered_signature"),
                            seed.leaderStudentId()
                    )
            );
            assertThat(verifyEx.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

            PaymentOrder afterFail = paymentOrderRepository.findById(order.getId()).orElseThrow();
            assertThat(afterFail.getStatus()).isEqualTo("FAILED");
            assertThat(paymentTransactionRepository.findByRazorpayPaymentId(rzpPayId))
                    .isPresent()
                    .get()
                    .extracting(PaymentTransaction::getStatus, PaymentTransaction::getVerifiedVia)
                    .containsExactly("FAILED", "FRONTEND_VERIFY");

            String missingOrderId = "order_delayed_" + UUID.randomUUID().toString().substring(0, 8);
            String capturedPayId = "pay_delayed_" + UUID.randomUUID().toString().substring(0, 8);
            String eventId = "evt_delayed_" + UUID.randomUUID().toString().substring(0, 8);
            String webhookBody = """
                    {"event":"payment.captured","payload":{"payment":{"entity":{"id":"%s","order_id":"%s","amount":50000,"currency":"INR","status":"captured"}}}}
                    """.formatted(capturedPayId, missingOrderId);
            String validWebhookSig = PaymentCryptoUtil.hmacSha256Hex(webhookBody, webhookSecret);

            ResponseStatusException missingEx = assertThrows(ResponseStatusException.class, () ->
                    paymentAndTicketService.processWebhook(webhookBody, validWebhookSig, eventId)
            );
            assertThat(missingEx.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

            PaymentWebhookEvent failedEvent = paymentWebhookEventRepository.findByEventId(eventId).orElseThrow();
            assertThat(failedEvent.getStatus()).isEqualTo("FAILED");

            paymentOrderRepository.saveAndFlush(
                    PaymentOrder.builder()
                            .registrationId(seed.registrationId())
                            .initiatedByStudentId(seed.leaderStudentId())
                            .razorpayOrderId(missingOrderId)
                            .amountPaise(50000L)
                            .currency("INR")
                            .status("CREATED")
                            .receipt("rcpt_del_" + UUID.randomUUID().toString().substring(0, 8))
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build()
            );

            paymentAndTicketService.processWebhook(webhookBody, validWebhookSig, eventId);

            PaymentWebhookEvent processedEvent = paymentWebhookEventRepository.findByEventId(eventId).orElseThrow();
            assertThat(processedEvent.getStatus()).isEqualTo("PROCESSED");
            assertThat(processedEvent.getAttemptCount()).isEqualTo(2);

            var issuedTickets = qrTicketRepository.findByRegistrationIdOrderByCreatedAtAsc(seed.registrationId());
            assertThat(issuedTickets).hasSize(2);

            QrTicket leaderTicket = issuedTickets.stream()
                    .filter(t -> t.getStudentId().equals(seed.leaderStudentId()))
                    .findFirst()
                    .orElseThrow();
            String opaqueToken = paymentAndTicketService.buildOpaqueToken(
                    leaderTicket.getTicketCode(), leaderTicket.getStudentId(), seed.registrationId(), leaderTicket.getTokenVersion()
            );
            var scanRes = paymentAndTicketService.scanAndValidateTicket(
                    new TicketScanRequest(opaqueToken, seed.hackathonId(), UUID.randomUUID()),
                    seed.leaderUserId(),
                    true
            );
            assertThat(scanRes.valid()).isTrue();
            assertThat(scanRes.result()).isEqualTo("VALID");
        } finally {
            cleanupFixture(seed);
        }
    }
}