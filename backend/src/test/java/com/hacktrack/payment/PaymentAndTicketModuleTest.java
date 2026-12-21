package com.hacktrack.payment;

import com.hacktrack.payment.controller.PaymentController;
import com.hacktrack.payment.controller.TicketController;
import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.entity.*;
import com.hacktrack.payment.integration.DefaultTicketAttendanceIntegrationAdapter;
import com.hacktrack.payment.integration.TicketAttendanceIntegrationPort;
import com.hacktrack.payment.integration.TicketAttendanceIntegrationPort.CheckpointValidationOutcome;
import com.hacktrack.payment.repository.*;
import com.hacktrack.payment.security.CurrentUserResolver;
import com.hacktrack.payment.service.PaymentAndTicketService;
import com.hacktrack.payment.service.PaymentFailureStateService;
import com.hacktrack.payment.service.RazorpayGatewayClient;
import com.hacktrack.payment.util.PaymentCryptoUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentAndTicketModuleTest {

    private PaymentOrderRepository orderRepo;
    private PaymentTransactionRepository txRepo;
    private PaymentWebhookEventRepository webhookRepo;
    private QrTicketRepository ticketRepo;
    private TicketValidationLogRepository validationLogRepo;
    private HackTrackLookupRepository lookupRepo;
    private RazorpayGatewayClient razorpayGateway;
    private PaymentFailureStateService failureStateService;
    private TicketAttendanceIntegrationPort attendancePort;
    private PaymentAndTicketService service;

    private static final String KEY_SECRET = "test_rzp_key_secret_123";
    private static final String WEBHOOK_SECRET = "test_rzp_webhook_secret_456";
    private static final String TICKET_SECRET = "test_ticket_hmac_secret_789";

    @BeforeEach
    void setUp() {
        orderRepo = mock(PaymentOrderRepository.class);
        txRepo = mock(PaymentTransactionRepository.class);
        webhookRepo = mock(PaymentWebhookEventRepository.class);
        ticketRepo = mock(QrTicketRepository.class);
        validationLogRepo = mock(TicketValidationLogRepository.class);
        lookupRepo = mock(HackTrackLookupRepository.class);
        razorpayGateway = mock(RazorpayGatewayClient.class);
        failureStateService = mock(PaymentFailureStateService.class);
        attendancePort = mock(TicketAttendanceIntegrationPort.class);

        when(attendancePort.validateCheckpoint(any(), any(), any()))
                .thenReturn(CheckpointValidationOutcome.ok());

        service = new PaymentAndTicketService(
                orderRepo,
                txRepo,
                webhookRepo,
                ticketRepo,
                validationLogRepo,
                lookupRepo,
                razorpayGateway,
                failureStateService,
                new ObjectMapper()
        );
        service.setAttendancePort(attendancePort);

        ReflectionTestUtils.setField(service, "razorpayKeyId", "rzp_test_key");
        ReflectionTestUtils.setField(service, "razorpayKeySecret", KEY_SECRET);
        ReflectionTestUtils.setField(service, "razorpayWebhookSecret", WEBHOOK_SECRET);
        ReflectionTestUtils.setField(service, "ticketHmacSecret", TICKET_SECRET);
    }

    @Test
    void capturedPaymentSucceedsAndGeneratesIndividualTicketsForAllMembers() throws Exception {
        UUID regId = UUID.randomUUID();
        UUID hackId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();
        UUID member2Id = UUID.randomUUID();

        PaymentOrder order = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_cap_1")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .receipt("rcpt_1")
                .build();

        String payId = "pay_cap_1";
        String sig = PaymentCryptoUtil.hmacSha256Hex("order_cap_1|" + payId, KEY_SECRET);

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_cap_1")).thenReturn(Optional.of(order));
        when(txRepo.findByRazorpayPaymentId(payId)).thenReturn(Optional.empty());
        when(txRepo.saveAndFlush(any())).thenAnswer(inv -> {
            PaymentTransaction tx = inv.getArgument(0);
            tx.setId(UUID.randomUUID());
            return tx;
        });
        when(razorpayGateway.fetchPayment(payId))
                .thenReturn(new RazorpayGatewayClient.GatewayPayment(payId, "order_cap_1", 50000L, "INR", "captured"));
        when(lookupRepo.findRegistrationContext(regId))
                .thenReturn(Optional.of(new HackTrackLookupRepository.RegistrationPaymentContext(
                        regId, hackId, "HackTrack 2026", teamId, "Alpha", leaderId, "PENDING_PAYMENT", BigDecimal.valueOf(500), "INR"
                )));
        when(lookupRepo.findTeamMemberStudentIds(teamId)).thenReturn(List.of(leaderId, member2Id));
        when(ticketRepo.findFirstByRegistrationIdAndStudentIdAndStatusIn(eq(regId), any(), any()))
                .thenReturn(Optional.empty());
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PaymentDetailsResponse resp = service.verifyPayment(new VerifyPaymentRequest("order_cap_1", payId, sig), leaderId);

        assertEquals("PAID", resp.status());
        verify(lookupRepo).markRegistrationConfirmed(regId);
        verify(ticketRepo, times(2)).save(any(QrTicket.class));
    }

    @Test
    void invalidSignatureDoesNotFailOrderOrPoisonPaymentIdAndAllowsLaterWebhookSuccess() {
        UUID regId = UUID.randomUUID();
        UUID hackId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        PaymentOrder order = PaymentOrder.builder()
                .id(orderId)
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_sig_safe")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .receipt("rcpt_safe")
                .build();

        String realPayId = "pay_real_123";

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_sig_safe")).thenReturn(Optional.of(order));
        when(txRepo.findByRazorpayPaymentId(realPayId)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.verifyPayment(new VerifyPaymentRequest("order_sig_safe", realPayId, "forged_sig"), leaderId));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("CREATED", order.getStatus());
        verify(failureStateService, never()).recordOrderFailure(any(), any(), any(), any(), any());
        verify(txRepo, never()).saveAndFlush(any());

        String rawPayload = """
                {"event":"payment.captured","payload":{"payment":{"entity":{"id":"pay_real_123","order_id":"order_sig_safe","amount":50000,"currency":"INR","status":"captured"}}}}
                """;
        String validWebhookSig = PaymentCryptoUtil.hmacSha256Hex(rawPayload, WEBHOOK_SECRET);
        PaymentWebhookEvent eventRow = PaymentWebhookEvent.builder()
                .id(UUID.randomUUID())
                .eventId("evt_recover_1")
                .status("RECEIVED")
                .attemptCount(1)
                .build();

        when(webhookRepo.findByEventIdForUpdate("evt_recover_1")).thenReturn(Optional.empty());
        when(webhookRepo.saveAndFlush(any())).thenReturn(eventRow);
        when(txRepo.saveAndFlush(any())).thenAnswer(inv -> {
            PaymentTransaction tx = inv.getArgument(0);
            tx.setId(UUID.randomUUID());
            return tx;
        });
        when(lookupRepo.findRegistrationContext(regId))
                .thenReturn(Optional.of(new HackTrackLookupRepository.RegistrationPaymentContext(
                        regId, hackId, "HackTrack 2026", teamId, "Alpha", leaderId, "PENDING_PAYMENT", BigDecimal.valueOf(500), "INR"
                )));
        when(lookupRepo.findTeamMemberStudentIds(teamId)).thenReturn(List.of(leaderId));
        when(ticketRepo.findFirstByRegistrationIdAndStudentIdAndStatusIn(eq(regId), eq(leaderId), any()))
                .thenReturn(Optional.empty());
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.processWebhook(rawPayload, validWebhookSig, "evt_recover_1");
        assertEquals("PAID", order.getStatus());
        assertEquals("PROCESSED", eventRow.getStatus());
    }

    @Test
    void gatewayFailedPaymentRecordsFailureWhileAuthorizedDoesNotPoisonOrder() throws Exception {
        UUID regId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        PaymentOrder order = PaymentOrder.builder()
                .id(orderId)
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_gw_1")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .receipt("rcpt_gw")
                .build();

        String authPayId = "pay_auth_1";
        String authSig = PaymentCryptoUtil.hmacSha256Hex("order_gw_1|" + authPayId, KEY_SECRET);

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_gw_1")).thenReturn(Optional.of(order));
        when(txRepo.findByRazorpayPaymentId(authPayId)).thenReturn(Optional.empty());
        when(razorpayGateway.fetchPayment(authPayId))
                .thenReturn(new RazorpayGatewayClient.GatewayPayment(authPayId, "order_gw_1", 50000L, "INR", "authorized"));

        ResponseStatusException authEx = assertThrows(ResponseStatusException.class,
                () -> service.verifyPayment(new VerifyPaymentRequest("order_gw_1", authPayId, authSig), leaderId));
        assertEquals(HttpStatus.BAD_REQUEST, authEx.getStatusCode());
        verify(failureStateService, never()).recordOrderFailure(any(), any(), any(), any(), any());

        String failedPayId = "pay_failed_1";
        String failedSig = PaymentCryptoUtil.hmacSha256Hex("order_gw_1|" + failedPayId, KEY_SECRET);
        when(txRepo.findByRazorpayPaymentId(failedPayId)).thenReturn(Optional.empty());
        when(razorpayGateway.fetchPayment(failedPayId))
                .thenReturn(new RazorpayGatewayClient.GatewayPayment(failedPayId, "order_gw_1", 50000L, "INR", "failed"));

        ResponseStatusException failEx = assertThrows(ResponseStatusException.class,
                () -> service.verifyPayment(new VerifyPaymentRequest("order_gw_1", failedPayId, failedSig), leaderId));
        assertEquals(HttpStatus.BAD_REQUEST, failEx.getStatusCode());
        verify(failureStateService).recordOrderFailure(eq(orderId), eq(failedPayId), eq(failedSig), eq("FRONTEND_VERIFY"), contains("failed"));
    }

    @Test
    void paymentIdBelongingToAnotherOrderCannotBeReused() {
        UUID leaderId = UUID.randomUUID();
        PaymentOrder order2 = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(UUID.randomUUID())
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_2")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .receipt("rcpt_2")
                .build();

        PaymentTransaction txOnOrder1 = PaymentTransaction.builder()
                .id(UUID.randomUUID())
                .paymentOrderId(UUID.randomUUID())
                .registrationId(UUID.randomUUID())
                .razorpayPaymentId("pay_shared")
                .status("CAPTURED")
                .build();

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_2")).thenReturn(Optional.of(order2));
        when(txRepo.findByRazorpayPaymentId("pay_shared")).thenReturn(Optional.of(txOnOrder1));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.verifyPayment(new VerifyPaymentRequest("order_2", "pay_shared", "any_sig"), leaderId));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(lookupRepo, never()).markRegistrationConfirmed(any());
    }

    @Test
    void webhookReturns503ForTemporaryMissingOrderAndIgnoresAlreadyProcessedDuplicateDelivery() {
        String rawPayload = """
                {"event":"payment.captured","payload":{"payment":{"entity":{"id":"pay_wh_1","order_id":"order_wh_1","amount":50000,"currency":"INR","status":"captured"}}}}
                """;
        String validSig = PaymentCryptoUtil.hmacSha256Hex(rawPayload, WEBHOOK_SECRET);

        ResponseStatusException badSig = assertThrows(ResponseStatusException.class,
                () -> service.processWebhook(rawPayload, "bad_sig", "evt_1"));
        assertEquals(HttpStatus.UNAUTHORIZED, badSig.getStatusCode());

        PaymentWebhookEvent eventRow = PaymentWebhookEvent.builder()
                .id(UUID.randomUUID())
                .eventId("evt_1")
                .eventType("payment.captured")
                .razorpayOrderId("order_wh_1")
                .razorpayPaymentId("pay_wh_1")
                .payload(rawPayload)
                .status("RECEIVED")
                .attemptCount(1)
                .build();

        when(webhookRepo.findByEventIdForUpdate("evt_1"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(eventRow))
                .thenReturn(Optional.of(eventRow));
        when(webhookRepo.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepo.findByRazorpayOrderIdForUpdate("order_wh_1")).thenReturn(Optional.empty());

        ResponseStatusException notReady = assertThrows(ResponseStatusException.class,
                () -> service.processWebhook(rawPayload, validSig, "evt_1"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, notReady.getStatusCode());
        verify(failureStateService).recordWebhookFailure(eq("evt_1"), eq("payment.captured"), eq("order_wh_1"), eq("pay_wh_1"), anyString(), contains("not yet available"));

        UUID regId = UUID.randomUUID();
        UUID hackId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();

        PaymentOrder order = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_wh_1")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .build();

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_wh_1")).thenReturn(Optional.of(order));
        when(txRepo.findByRazorpayPaymentId("pay_wh_1")).thenReturn(Optional.empty());
        when(txRepo.saveAndFlush(any())).thenAnswer(inv -> {
            PaymentTransaction tx = inv.getArgument(0);
            tx.setId(UUID.randomUUID());
            return tx;
        });
        when(lookupRepo.findRegistrationContext(regId))
                .thenReturn(Optional.of(new HackTrackLookupRepository.RegistrationPaymentContext(
                        regId, hackId, "HackTrack", teamId, "Team", leaderId, "PENDING_PAYMENT", BigDecimal.valueOf(500), "INR"
                )));
        when(lookupRepo.findTeamMemberStudentIds(teamId)).thenReturn(List.of(leaderId));
        when(ticketRepo.findFirstByRegistrationIdAndStudentIdAndStatusIn(eq(regId), eq(leaderId), any()))
                .thenReturn(Optional.empty());
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.processWebhook(rawPayload, validSig, "evt_1");
        assertEquals("PROCESSED", eventRow.getStatus());
        assertEquals(2, eventRow.getAttemptCount());

        service.processWebhook(rawPayload, validSig, "evt_1");
        verify(txRepo, times(1)).saveAndFlush(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"CHECKED_IN", "REVOKED", "EXPIRED", "INACTIVE", "FAILED", "SUSPENDED"})
    void scanRejectsEveryNonActiveTicketStatus(String nonActiveStatus) {
        UUID studentId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        UUID hackId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        UUID validatorUserId = UUID.randomUUID();
        UUID checkpointId = UUID.randomUUID();

        String ticketCode = "HT-STAT01";
        String rawToken = service.buildOpaqueToken(ticketCode, studentId, regId, 1);
        String tokenHash = PaymentCryptoUtil.sha256Hex(rawToken);

        QrTicket ticket = QrTicket.builder()
                .id(UUID.randomUUID())
                .ticketCode(ticketCode)
                .tokenHash(tokenHash)
                .tokenVersion(1)
                .registrationId(regId)
                .hackathonId(hackId)
                .studentId(studentId)
                .paymentTransactionId(txId)
                .status(nonActiveStatus)
                .build();

        when(ticketRepo.findByTokenHashForUpdate(tokenHash)).thenReturn(Optional.of(ticket));
        when(txRepo.findById(txId)).thenReturn(Optional.of(PaymentTransaction.builder()
                .id(txId)
                .registrationId(regId)
                .status("CAPTURED")
                .build()));
        when(lookupRepo.findRegistrationContext(regId)).thenReturn(Optional.of(
                new HackTrackLookupRepository.RegistrationPaymentContext(
                        regId, hackId, "HackTrack", UUID.randomUUID(), "Team", studentId, "CONFIRMED", BigDecimal.TEN, "INR"
                )
        ));
        when(lookupRepo.isStudentInRegistrationTeam(regId, studentId)).thenReturn(true);

        TicketScanResponse resp = service.scanAndValidateTicket(new TicketScanRequest(rawToken, hackId, checkpointId), validatorUserId, true);
        assertFalse(resp.valid());
        assertNotEquals("VALID", resp.result());
        verify(attendancePort, never()).recordQrCheckIn(any());
    }

    @Test
    void checkpointValidationRejectsInactiveOrInvalidCheckpointAndRecordsAttendanceOnValidCheckIn() {
        UUID studentId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        UUID hackId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        UUID validatorUserId = UUID.randomUUID();
        UUID badCheckpointId = UUID.randomUUID();
        UUID goodCheckpointId = UUID.randomUUID();

        String ticketCode = "HT-SCAN001";
        String rawToken = service.buildOpaqueToken(ticketCode, studentId, regId, 1);
        String tokenHash = PaymentCryptoUtil.sha256Hex(rawToken);

        QrTicket ticket = QrTicket.builder()
                .id(UUID.randomUUID())
                .ticketCode(ticketCode)
                .tokenHash(tokenHash)
                .tokenVersion(1)
                .registrationId(regId)
                .hackathonId(hackId)
                .studentId(studentId)
                .paymentTransactionId(txId)
                .status("ACTIVE")
                .build();

        when(ticketRepo.findByTokenHashForUpdate(tokenHash)).thenReturn(Optional.of(ticket));
        when(txRepo.findById(txId)).thenReturn(Optional.of(PaymentTransaction.builder()
                .id(txId)
                .registrationId(regId)
                .status("CAPTURED")
                .build()));
        when(lookupRepo.findRegistrationContext(regId)).thenReturn(Optional.of(
                new HackTrackLookupRepository.RegistrationPaymentContext(
                        regId, hackId, "HackTrack", UUID.randomUUID(), "Team", studentId, "CONFIRMED", BigDecimal.TEN, "INR"
                )
        ));
        when(lookupRepo.isStudentInRegistrationTeam(regId, studentId)).thenReturn(true);

        when(attendancePort.validateCheckpoint(eq(badCheckpointId), eq(hackId), any()))
                .thenReturn(CheckpointValidationOutcome.rejected("CHECKPOINT_EXPIRED", "Checkpoint check-in window has expired"));

        TicketScanResponse rejected = service.scanAndValidateTicket(new TicketScanRequest(rawToken, hackId, badCheckpointId), validatorUserId, true);
        assertFalse(rejected.valid());
        assertEquals("CHECKPOINT_EXPIRED", rejected.result());
        assertEquals("ACTIVE", ticket.getStatus());
        verify(attendancePort, never()).recordQrCheckIn(any());

        when(attendancePort.validateCheckpoint(eq(goodCheckpointId), eq(hackId), any()))
                .thenReturn(CheckpointValidationOutcome.ok());

        TicketScanResponse first = service.scanAndValidateTicket(new TicketScanRequest(rawToken, hackId, goodCheckpointId), validatorUserId, true);
        assertTrue(first.valid());
        assertEquals("VALID", first.result());
        assertEquals("CHECKED_IN", ticket.getStatus());
        verify(attendancePort, times(1)).recordQrCheckIn(any());

        TicketScanResponse second = service.scanAndValidateTicket(new TicketScanRequest(rawToken, hackId, goodCheckpointId), validatorUserId, true);
        assertFalse(second.valid());
        assertEquals("ALREADY_CHECKED_IN", second.result());
        verify(attendancePort, times(1)).recordQrCheckIn(any());
    }

    @Test
    void roleAnnotationsAndResolverEnforceStrictStudentAndOrganizerIsolation() throws NoSuchMethodException {
        CurrentUserResolver resolver = new CurrentUserResolver(mock(org.springframework.jdbc.core.JdbcTemplate.class));
        var organizerAuth = new TestingAuthenticationToken(
                UUID.randomUUID().toString(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER"))
        );
        organizerAuth.setAuthenticated(true);

        ResponseStatusException nonStudentEx = assertThrows(ResponseStatusException.class,
                () -> resolver.resolveStudentId(organizerAuth));
        assertEquals(HttpStatus.FORBIDDEN, nonStudentEx.getStatusCode());

        Method createOrderMethod = PaymentController.class.getMethod("createOrder", CreateOrderRequest.class, org.springframework.security.core.Authentication.class);
        assertEquals("hasRole('STUDENT')", createOrderMethod.getAnnotation(PreAuthorize.class).value());

        Method myTicketsMethod = TicketController.class.getMethod("getMyTickets", org.springframework.security.core.Authentication.class);
        assertEquals("hasRole('STUDENT')", myTicketsMethod.getAnnotation(PreAuthorize.class).value());

        Method checkInMethod = TicketController.class.getMethod("checkInTicket", TicketScanRequest.class, org.springframework.security.core.Authentication.class);
        assertEquals("hasAnyRole('ORGANIZER', 'ADMIN')", checkInMethod.getAnnotation(PreAuthorize.class).value());
    }

    @Test
    void defaultAttendanceAdapterFailsClosedWith503WhenTablesAreMissing() {
        org.springframework.jdbc.core.JdbcTemplate jdbc = mock(org.springframework.jdbc.core.JdbcTemplate.class);
        when(jdbc.queryForObject(eq("SELECT to_regclass(?)"), eq(String.class), any())).thenReturn(null);

        DefaultTicketAttendanceIntegrationAdapter realAdapter = new DefaultTicketAttendanceIntegrationAdapter(jdbc);

        ResponseStatusException cpEx = assertThrows(ResponseStatusException.class,
                () -> realAdapter.validateCheckpoint(UUID.randomUUID(), UUID.randomUUID(), java.time.Instant.now()));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, cpEx.getStatusCode());

        ResponseStatusException recEx = assertThrows(ResponseStatusException.class,
                () -> realAdapter.recordQrCheckIn(new TicketAttendanceIntegrationPort.QrAttendanceCheckInCommand(
                        UUID.randomUUID(), "HT-1", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        UUID.randomUUID(), "QR_CHECK_IN", java.time.Instant.now(), "VERIFIED", UUID.randomUUID()
                )));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, recEx.getStatusCode());
    }
}