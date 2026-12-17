package com.hacktrack.payment;

import com.hacktrack.payment.dto.PaymentTicketDtos.TicketScanRequest;
import com.hacktrack.payment.dto.PaymentTicketDtos.TicketScanResponse;
import com.hacktrack.payment.dto.PaymentTicketDtos.VerifyPaymentRequest;
import com.hacktrack.payment.entity.PaymentOrder;
import com.hacktrack.payment.entity.PaymentWebhookEvent;
import com.hacktrack.payment.entity.QrTicket;
import com.hacktrack.payment.integration.TicketAttendanceIntegrationPort;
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
        final UUID otherHackathonId = UUID.randomUUID();
        final UUID teamId = UUID.randomUUID();
        final UUID secondTeamId = UUID.randomUUID();
        final UUID registrationId = UUID.randomUUID();
        final UUID secondRegistrationId = UUID.randomUUID();
        final List<UUID> teamMemberRowIds = new ArrayList<>();
        final List<UUID> trackedOrderIds = new ArrayList<>();
        final List<String> trackedWebhookEventIds = new ArrayList<>();
        final List<UUID> trackedCheckpointIds = new ArrayList<>();
        boolean createdTempAttendanceTables = false;
    }

    private boolean tableExists(String tableName) {
        return jdbc.queryForObject("SELECT to_regclass(?)", String.class, "public." + tableName) != null;
    }

    private void ensureV10AttendanceTablesForTest(SeededFixture f) {
    boolean cpExists = tableExists("attendance_checkpoints");
    boolean recExists = tableExists("attendance_records");

    if (!cpExists && !recExists) {
        f.createdTempAttendanceTables = true;

        jdbc.execute("""
                CREATE TABLE attendance_checkpoints (
                    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                    hackathon_id UUID NOT NULL REFERENCES hackathons(id),
                    checkpoint_name VARCHAR(255) NOT NULL,
                    checkpoint_type VARCHAR(255) NOT NULL,
                    active_from TIMESTAMP,
                    active_until TIMESTAMP,
                    status VARCHAR(255) NOT NULL
                )
                """);

        jdbc.execute("""
                CREATE TABLE attendance_records (
                    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                    ticket_id UUID NOT NULL REFERENCES qr_tickets(id),
                    checkpoint_id UUID NOT NULL REFERENCES attendance_checkpoints(id),
                    attendance_type VARCHAR(255) NOT NULL,
                    scanned_at TIMESTAMP NOT NULL,
                    verification_status VARCHAR(255) NOT NULL,
                    verified_by UUID REFERENCES users(id),
                    CONSTRAINT uk_ticket_checkpoint_type
                        UNIQUE (ticket_id, checkpoint_id, attendance_type)
                )
                """);
    } else if (!cpExists || !recExists) {
        throw new IllegalStateException(
                "Incomplete V10 attendance schema: both attendance tables must exist");
    }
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
                    INSERT INTO hackathons (
                        id, created_by, title, description, mode,
                        registration_start, registration_deadline, start_date, end_date,
                        registration_fee, currency, min_team_size, max_team_size, status, created_at, updated_at
                    ) VALUES (
                        ?, ?, ?, 'Other hackathon', 'OFFLINE',
                        ?, ?, ?, ?,
                        ?, 'INR', 1, 4, 'PUBLISHED', ?, ?
                    )
                    """,
                    f.otherHackathonId,
                    f.leaderUserId,
                    "Other Hack PG Test " + suffix,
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
            jdbc.update("""
                    INSERT INTO teams (id, hackathon_id, team_name, leader_student_id, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, f.secondTeamId, f.otherHackathonId, "Team2 " + suffix, f.leaderStudentId, now, now);

            UUID tm1 = UUID.randomUUID();
            UUID tm2 = UUID.randomUUID();
            UUID tm3 = UUID.randomUUID();
            f.teamMemberRowIds.add(tm1);
            f.teamMemberRowIds.add(tm2);
            f.teamMemberRowIds.add(tm3);

            jdbc.update("""
                    INSERT INTO team_members (id, team_id, hackathon_id, student_id, member_role, joined_at)
                    VALUES (?, ?, ?, ?, 'LEADER', ?)
                    """, tm1, f.teamId, f.hackathonId, f.leaderStudentId, now);

            jdbc.update("""
                    INSERT INTO team_members (id, team_id, hackathon_id, student_id, member_role, joined_at)
                    VALUES (?, ?, ?, ?, 'MEMBER', ?)
                    """, tm2, f.teamId, f.hackathonId, f.memberStudentId, now);
            jdbc.update("""
                    INSERT INTO team_members (id, team_id, hackathon_id, student_id, member_role, joined_at)
                    VALUES (?, ?, ?, ?, 'LEADER', ?)
                    """, tm3, f.secondTeamId, f.otherHackathonId, f.leaderStudentId, now);

            jdbc.update("""
                    INSERT INTO registrations (id, hackathon_id, team_id, submitted_by_student_id, status, registered_at, updated_at)
                    VALUES (?, ?, ?, ?, 'PENDING_PAYMENT', ?, ?)
                    """, f.registrationId, f.hackathonId, f.teamId, f.leaderStudentId, now, now);
            jdbc.update("""
                    INSERT INTO registrations (id, hackathon_id, team_id, submitted_by_student_id, status, registered_at, updated_at)
                    VALUES (?, ?, ?, ?, 'PENDING_PAYMENT', ?, ?)
                    """, f.secondRegistrationId, f.otherHackathonId, f.secondTeamId, f.leaderStudentId, now, now);
        });
        return f;
    }

    private void cleanupFixture(SeededFixture f) {
        txTemplate.executeWithoutResult(status -> {
            if (f.createdTempAttendanceTables) {
                jdbc.execute("DROP TABLE IF EXISTS attendance_records");
                jdbc.execute("DROP TABLE IF EXISTS attendance_checkpoints");
            } else if (tableExists("attendance_records")) {
                jdbc.update("DELETE FROM attendance_records WHERE ticket_id IN (SELECT id FROM qr_tickets WHERE registration_id = ?)",
                        f.registrationId);
                for (UUID cpId : f.trackedCheckpointIds) {
                    jdbc.update("DELETE FROM attendance_checkpoints WHERE id = ?", cpId);
                }
            }

            jdbc.update("DELETE FROM ticket_validation_logs WHERE hackathon_id IN (?, ?) OR ticket_id IN (SELECT id FROM qr_tickets WHERE registration_id = ?)",
                    f.hackathonId, f.otherHackathonId, f.registrationId);
            jdbc.update("DELETE FROM qr_tickets WHERE registration_id IN (?, ?)", f.registrationId, f.secondRegistrationId);

            for (String evtId : f.trackedWebhookEventIds) {
                jdbc.update("DELETE FROM payment_webhook_events WHERE event_id = ?", evtId);
            }

            jdbc.update("DELETE FROM payment_transactions WHERE registration_id IN (?, ?)", f.registrationId, f.secondRegistrationId);
            jdbc.update("DELETE FROM payment_orders WHERE registration_id IN (?, ?)", f.registrationId, f.secondRegistrationId);

            jdbc.update("DELETE FROM registrations WHERE id IN (?, ?)", f.registrationId, f.secondRegistrationId);
            for (UUID tmId : f.teamMemberRowIds) {
                jdbc.update("DELETE FROM team_members WHERE id = ?", tmId);
            }
            jdbc.update("DELETE FROM teams WHERE id IN (?, ?)", f.teamId, f.secondTeamId);
            jdbc.update("DELETE FROM hackathons WHERE id IN (?, ?)", f.hackathonId, f.otherHackathonId);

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
    void invalidSignatureDoesNotPoisonOrderAndWebhookRetryReturns503UntilOrderExistsInPostgres() {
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

            // Webhook arriving before order exists returns 503 SERVICE_UNAVAILABLE (not 202) and stays retryable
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
            assertThat(failedEvent.getProcessedAt()).isNull();

            // Once the order is created, retrying the same event_id succeeds and marks PROCESSED
            PaymentOrder delayedOrder = paymentOrderRepository.saveAndFlush(
                    PaymentOrder.builder()
                            .registrationId(f.secondRegistrationId)
                            .initiatedByStudentId(f.leaderStudentId)
                            .razorpayOrderId(missingOrderId)
                            .amountPaise(50000L)
                            .currency("INR")
                            .status("CREATED")
                            .receipt("rcpt_del_" + UUID.randomUUID().toString().substring(0, 8))
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build()
            );
            f.trackedOrderIds.add(delayedOrder.getId());

            paymentAndTicketService.processWebhook(delayedBody, delayedSig, delayedEventId);

            PaymentWebhookEvent processedEvent = paymentWebhookEventRepository.findByEventId(delayedEventId).orElseThrow();
            assertThat(processedEvent.getStatus()).isEqualTo("PROCESSED");
            assertThat(processedEvent.getAttemptCount()).isEqualTo(2);
            assertThat(processedEvent.getProcessedAt()).isNotNull();

            // Duplicate delivery after PROCESSED is idempotent
            paymentAndTicketService.processWebhook(delayedBody, delayedSig, delayedEventId);
            assertThat(qrTicketRepository.findByRegistrationIdOrderByCreatedAtAsc(f.secondRegistrationId)).hasSize(1);
        } finally {
            cleanupFixture(f);
        }
    }

    @Test
    void enforcesV10CheckpointValidationFailClosedBehaviorAndAtomicAttendanceRecordsInPostgres() {
        SeededFixture f = seedValidRegistrationFixture();
        try {
            String rzpOrderId = "order_chk_" + UUID.randomUUID().toString().substring(0, 10);
            String rzpPayId = "pay_chk_" + UUID.randomUUID().toString().substring(0, 10);
            String evtId = "evt_chk_" + UUID.randomUUID().toString().substring(0, 10);
            f.trackedWebhookEventIds.add(evtId);

            PaymentOrder order = paymentOrderRepository.saveAndFlush(
                    PaymentOrder.builder()
                            .registrationId(f.registrationId)
                            .initiatedByStudentId(f.leaderStudentId)
                            .razorpayOrderId(rzpOrderId)
                            .amountPaise(50000L)
                            .currency("INR")
                            .status("CREATED")
                            .receipt("rcpt_chk_" + UUID.randomUUID().toString().substring(0, 10))
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build()
            );
            f.trackedOrderIds.add(order.getId());

            String webhookBody = """
                    {"event":"payment.captured","payload":{"payment":{"entity":{"id":"%s","order_id":"%s","amount":50000,"currency":"INR","status":"captured"}}}}
                    """.formatted(rzpPayId, rzpOrderId);
            String sig = PaymentCryptoUtil.hmacSha256Hex(webhookBody, webhookSecret);
            paymentAndTicketService.processWebhook(webhookBody, sig, evtId);

            var issuedTickets = qrTicketRepository.findByRegistrationIdOrderByCreatedAtAsc(f.registrationId);
            assertThat(issuedTickets).hasSize(2);

            QrTicket leaderTicket = issuedTickets.stream()
                    .filter(t -> t.getStudentId().equals(f.leaderStudentId))
                    .findFirst()
                    .orElseThrow();
            QrTicket memberTicket = issuedTickets.stream()
                    .filter(t -> t.getStudentId().equals(f.memberStudentId))
                    .findFirst()
                    .orElseThrow();

            String leaderToken = paymentAndTicketService.buildOpaqueToken(
                    leaderTicket.getTicketCode(), leaderTicket.getStudentId(), f.registrationId, leaderTicket.getTokenVersion()
            );
            String memberToken = paymentAndTicketService.buildOpaqueToken(
                    memberTicket.getTicketCode(), memberTicket.getStudentId(), f.registrationId, memberTicket.getTokenVersion()
            );

            // 1. Fail-closed check: when attendance_checkpoints table does not exist, returns 503 SERVICE_UNAVAILABLE
            if (!tableExists("attendance_checkpoints")) {
                ResponseStatusException unavailEx = assertThrows(ResponseStatusException.class, () ->
                        paymentAndTicketService.scanAndValidateTicket(
                                new TicketScanRequest(leaderToken, f.hackathonId, UUID.randomUUID()),
                                f.leaderUserId,
                                true
                        )
                );
                assertThat(unavailEx.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                assertThat(qrTicketRepository.findById(leaderTicket.getId()).orElseThrow().getStatus()).isEqualTo("ACTIVE");
            }

            // 2. Provision V10 attendance_checkpoints & attendance_records schema in Postgres
            ensureV10AttendanceTablesForTest(f);

        UUID activeCpId = UUID.randomUUID();
        UUID inactiveCpId = UUID.randomUUID();
        UUID futureCpId = UUID.randomUUID();
        UUID otherHackCpId = UUID.randomUUID();
        UUID expiredCpId = UUID.randomUUID();

f.trackedCheckpointIds.addAll(
        List.of(activeCpId, inactiveCpId, futureCpId, otherHackCpId, expiredCpId)
);

Timestamp past = Timestamp.from(Instant.now().minus(1, ChronoUnit.HOURS));
Timestamp future = Timestamp.from(Instant.now().plus(2, ChronoUnit.HOURS));
Timestamp expired = Timestamp.from(Instant.now().minus(30, ChronoUnit.MINUTES));

// Valid active checkpoint
jdbc.update("""
        INSERT INTO attendance_checkpoints
        (id, hackathon_id, checkpoint_name, checkpoint_type, active_from, active_until, status)
        VALUES (?, ?, 'Main Gate', 'ENTRY', ?, NULL, 'ACTIVE')
        """,
        activeCpId, f.hackathonId, past);

// Inactive checkpoint
jdbc.update("""
        INSERT INTO attendance_checkpoints
        (id, hackathon_id, checkpoint_name, checkpoint_type, active_from, active_until, status)
        VALUES (?, ?, 'Closed Gate', 'ENTRY', ?, NULL, 'INACTIVE')
        """,
        inactiveCpId, f.hackathonId, past);

// Checkpoint whose active_from is in the future
jdbc.update("""
        INSERT INTO attendance_checkpoints
        (id, hackathon_id, checkpoint_name, checkpoint_type, active_from, active_until, status)
        VALUES (?, ?, 'Day 2 Gate', 'ENTRY', ?, NULL, 'ACTIVE')
        """,
        futureCpId, f.hackathonId, future);

// Checkpoint belonging to another hackathon
jdbc.update("""
        INSERT INTO attendance_checkpoints
        (id, hackathon_id, checkpoint_name, checkpoint_type, active_from, active_until, status)
        VALUES (?, ?, 'Other Gate', 'ENTRY', ?, NULL, 'ACTIVE')
        """,
        otherHackCpId, f.otherHackathonId, past);

// Active checkpoint whose active_until has already expired
jdbc.update("""
        INSERT INTO attendance_checkpoints
        (id, hackathon_id, checkpoint_name, checkpoint_type, active_from, active_until, status)
        VALUES (?, ?, 'Expired Gate', 'ENTRY', ?, ?, 'ACTIVE')
        """,
        expiredCpId, f.hackathonId, past, expired);


            // 3. Nonexistent checkpoint is rejected
            TicketScanResponse nonExistentRes = paymentAndTicketService.scanAndValidateTicket(
                    new TicketScanRequest(leaderToken, f.hackathonId, UUID.randomUUID()),
                    f.leaderUserId,
                    true
            );
            assertThat(nonExistentRes.valid()).isFalse();
            assertThat(nonExistentRes.result()).isEqualTo("INVALID_CHECKPOINT");

            // 4. Checkpoint belonging to another hackathon is rejected
            TicketScanResponse wrongHackRes = paymentAndTicketService.scanAndValidateTicket(
                    new TicketScanRequest(leaderToken, f.hackathonId, otherHackCpId),
                    f.leaderUserId,
                    true
            );
            assertThat(wrongHackRes.valid()).isFalse();
            assertThat(wrongHackRes.result()).isEqualTo("CHECKPOINT_HACKATHON_MISMATCH");

            // 5. Inactive checkpoint is rejected
            TicketScanResponse inactiveRes = paymentAndTicketService.scanAndValidateTicket(
                    new TicketScanRequest(leaderToken, f.hackathonId, inactiveCpId),
                    f.leaderUserId,
                    true
            );
            assertThat(inactiveRes.valid()).isFalse();
            assertThat(inactiveRes.result()).isEqualTo("CHECKPOINT_INACTIVE");

            // 6. Checkpoint outside permitted active_from time window is rejected
            TicketScanResponse futureRes = paymentAndTicketService.scanAndValidateTicket(
                    new TicketScanRequest(leaderToken, f.hackathonId, futureCpId),
                    f.leaderUserId,
                    true
            );
            assertThat(futureRes.valid()).isFalse();
            assertThat(futureRes.result()).isEqualTo("CHECKPOINT_INACTIVE");


// 7. Expired checkpoint is rejected even when its status is ACTIVE
TicketScanResponse expiredRes = paymentAndTicketService.scanAndValidateTicket(
        new TicketScanRequest(leaderToken, f.hackathonId, expiredCpId),
        f.leaderUserId,
        true
);

assertThat(expiredRes.valid()).isFalse();
assertThat(expiredRes.result()).isEqualTo("CHECKPOINT_INACTIVE");

// The rejected scan must not check in the ticket
assertThat(
        qrTicketRepository.findById(leaderTicket.getId())
                .orElseThrow()
                .getStatus()
).isEqualTo("ACTIVE");

// No attendance record should be created for the expired checkpoint
Integer expiredRecordCount = jdbc.queryForObject(
        "SELECT COUNT(*) FROM attendance_records WHERE ticket_id = ? AND checkpoint_id = ?",
        Integer.class,
        leaderTicket.getId(),
        expiredCpId
);

assertThat(expiredRecordCount).isZero();


            // 7. Valid ticket + valid ACTIVE checkpoint succeeds and inserts row into attendance_records
            TicketScanResponse validRes = paymentAndTicketService.scanAndValidateTicket(
                    new TicketScanRequest(leaderToken, f.hackathonId, activeCpId),
                    f.leaderUserId,
                    true
            );
            assertThat(validRes.valid()).isTrue();
            assertThat(validRes.result()).isEqualTo("VALID");
            assertThat(qrTicketRepository.findById(leaderTicket.getId()).orElseThrow().getStatus()).isEqualTo("CHECKED_IN");

            Integer recordedCount = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM attendance_records WHERE ticket_id = ? AND checkpoint_id = ? AND attendance_type = 'QR_CHECK_IN' AND verification_status = 'VERIFIED' AND verified_by = ?",
                    Integer.class,
                    leaderTicket.getId(),
                    activeCpId,
                    f.leaderUserId
            );
            assertThat(recordedCount).isEqualTo(1);

            // 8. Duplicate attendance record / duplicate check-in is rejected
            TicketScanResponse dupScanRes = paymentAndTicketService.scanAndValidateTicket(
                    new TicketScanRequest(leaderToken, f.hackathonId, activeCpId),
                    f.leaderUserId,
                    true
            );
            assertThat(dupScanRes.valid()).isFalse();
            assertThat(dupScanRes.result()).isEqualTo("ALREADY_CHECKED_IN");

            // 9. Duplicate attendance constraint on attendance_records rolls back ticket status atomically
            jdbc.update("""
                    INSERT INTO attendance_records (id, ticket_id, checkpoint_id, attendance_type, scanned_at, verification_status, verified_by)
                    VALUES (?, ?, ?, 'QR_CHECK_IN', CURRENT_TIMESTAMP, 'VERIFIED', ?)
                    """, UUID.randomUUID(), memberTicket.getId(), activeCpId, f.leaderUserId);

            ResponseStatusException dupRecordEx = assertThrows(ResponseStatusException.class, () ->
                    paymentAndTicketService.scanAndValidateTicket(
                            new TicketScanRequest(memberToken, f.hackathonId, activeCpId),
                            f.leaderUserId,
                            true
                    )
            );
            assertThat(dupRecordEx.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

            QrTicket memberAfterRollback = qrTicketRepository.findById(memberTicket.getId()).orElseThrow();
            assertThat(memberAfterRollback.getStatus()).isEqualTo("ACTIVE");
            assertThat(memberAfterRollback.getCheckedInAt()).isNull();
        } finally {
            cleanupFixture(f);
        }
    }
}