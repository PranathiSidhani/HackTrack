package com.hacktrack.payment;

import com.hacktrack.payment.controller.PaymentController;
import com.hacktrack.payment.controller.TicketController;
import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.entity.*;
import com.hacktrack.payment.repository.*;
import com.hacktrack.payment.security.CurrentUserResolver;
import com.hacktrack.payment.service.PaymentAndTicketService;
import com.hacktrack.payment.service.PaymentFailureStateService;
import com.hacktrack.payment.service.RazorpayGatewayClient;
import com.hacktrack.payment.util.PaymentCryptoUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
    void authorizedPaymentIsStrictlyRejectedAndDoesNotConfirmOrIssueTickets() throws Exception {
        UUID regId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        PaymentOrder order = PaymentOrder.builder()
                .id(orderId)
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_auth_1")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .receipt("rcpt_auth")
                .build();

        String payId = "pay_auth_1";
        String sig = PaymentCryptoUtil.hmacSha256Hex("order_auth_1|" + payId, KEY_SECRET);

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_auth_1")).thenReturn(Optional.of(order));
        when(txRepo.findByRazorpayPaymentId(payId)).thenReturn(Optional.empty());
        when(razorpayGateway.fetchPayment(payId))
                .thenReturn(new RazorpayGatewayClient.GatewayPayment(payId, "order_auth_1", 50000L, "INR", "authorized"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.verifyPayment(new VerifyPaymentRequest("order_auth_1", payId, sig), leaderId));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(failureStateService).recordOrderFailure(eq(orderId), eq(payId), eq(sig), eq("FRONTEND_VERIFY"), contains("authorized"));
        verify(lookupRepo, never()).markRegistrationConfirmed(any());
        verify(ticketRepo, never()).save(any());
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
    void duplicateVerificationIsIdempotentAndDoesNotCreateDuplicateTickets() throws Exception {
        UUID regId = UUID.randomUUID();
        UUID hackId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();

        PaymentOrder order = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_idem")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .receipt("rcpt_idem")
                .build();

        String payId = "pay_idem";
        String sig = PaymentCryptoUtil.hmacSha256Hex("order_idem|" + payId, KEY_SECRET);

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_idem")).thenReturn(Optional.of(order));
        when(txRepo.findByRazorpayPaymentId(payId)).thenReturn(Optional.empty());
        when(txRepo.saveAndFlush(any())).thenAnswer(inv -> {
            PaymentTransaction tx = inv.getArgument(0);
            tx.setId(UUID.randomUUID());
            return tx;
        });
        when(razorpayGateway.fetchPayment(payId))
                .thenReturn(new RazorpayGatewayClient.GatewayPayment(payId, "order_idem", 50000L, "INR", "captured"));
        when(lookupRepo.findRegistrationContext(regId))
                .thenReturn(Optional.of(new HackTrackLookupRepository.RegistrationPaymentContext(
                        regId, hackId, "HackTrack 2026", teamId, "Alpha", leaderId, "PENDING_PAYMENT", BigDecimal.valueOf(500), "INR"
                )));
        when(lookupRepo.findTeamMemberStudentIds(teamId)).thenReturn(List.of(leaderId));
        when(ticketRepo.findFirstByRegistrationIdAndStudentIdAndStatusIn(eq(regId), eq(leaderId), any()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(QrTicket.builder().id(UUID.randomUUID()).status("ACTIVE").build()));
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.verifyPayment(new VerifyPaymentRequest("order_idem", payId, sig), leaderId);
        PaymentDetailsResponse second = service.verifyPayment(new VerifyPaymentRequest("order_idem", payId, sig), leaderId);

        assertEquals("PAID", second.status());
        verify(ticketRepo, times(1)).save(any(QrTicket.class));
    }

    @Test
    void createOrderReusesExistingActiveCreatedOrderForSameRegistration() throws Exception {
        UUID regId = UUID.randomUUID();
        UUID leaderId = UUID.randomUUID();
        UUID existingOrderId = UUID.randomUUID();

        when(lookupRepo.findRegistrationContext(regId))
                .thenReturn(Optional.of(new HackTrackLookupRepository.RegistrationPaymentContext(
                        regId, UUID.randomUUID(), "HackTrack", UUID.randomUUID(), "Team", leaderId, "PENDING_PAYMENT",
                        BigDecimal.valueOf(500), "INR"
                )));
        when(orderRepo.findFirstByRegistrationIdAndStatus(regId, "PAID")).thenReturn(Optional.empty());
        when(orderRepo.findFirstByRegistrationIdAndStatusOrderByCreatedAtDesc(regId, "CREATED"))
                .thenReturn(Optional.of(PaymentOrder.builder()
                        .id(existingOrderId)
                        .registrationId(regId)
                        .initiatedByStudentId(leaderId)
                        .razorpayOrderId("order_existing_created")
                        .amountPaise(50000L)
                        .currency("INR")
                        .status("CREATED")
                        .build()));

        CreateOrderResponse res = service.createOrder(regId, leaderId);

        assertEquals(existingOrderId, res.paymentOrderId());
        assertEquals("order_existing_created", res.razorpayOrderId());
        verify(razorpayGateway, never()).createOrder(anyLong(), anyString(), anyString(), anyString());
    }

    @Test
    void webhookRejectsInvalidSignatureAndAcceptsRetryAfterTemporaryOrderNotFound() {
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
                .thenReturn(Optional.of(eventRow));
        when(webhookRepo.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepo.findByRazorpayOrderIdForUpdate("order_wh_1")).thenReturn(Optional.empty());

        ResponseStatusException notReady = assertThrows(ResponseStatusException.class,
                () -> service.processWebhook(rawPayload, validSig, "evt_1"));
        assertEquals(HttpStatus.ACCEPTED, notReady.getStatusCode());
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
    }

    @Test
    void paymentFailedWebhookCannotOverwriteAlreadyPaidOrder() {
        String failedPayload = """
                {"event":"payment.failed","payload":{"payment":{"entity":{"id":"pay_fail_late","order_id":"order_paid_1","amount":50000,"currency":"INR","status":"failed","error_description":"Bank timeout"}}}}
                """;
        String validSig = PaymentCryptoUtil.hmacSha256Hex(failedPayload, WEBHOOK_SECRET);

        PaymentWebhookEvent eventRow = PaymentWebhookEvent.builder()
                .id(UUID.randomUUID())
                .eventId("evt_late_fail")
                .status("RECEIVED")
                .attemptCount(1)
                .build();

        PaymentOrder alreadyPaid = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(UUID.randomUUID())
                .razorpayOrderId("order_paid_1")
                .status("PAID")
                .build();

        when(webhookRepo.findByEventIdForUpdate("evt_late_fail")).thenReturn(Optional.empty());
        when(webhookRepo.saveAndFlush(any())).thenReturn(eventRow);
        when(orderRepo.findByRazorpayOrderIdForUpdate("order_paid_1")).thenReturn(Optional.of(alreadyPaid));

        service.processWebhook(failedPayload, validSig, "evt_late_fail");

        assertEquals("PAID", alreadyPaid.getStatus());
        verify(failureStateService, never()).recordOrderFailure(any(), any(), any(), any(), any());
    }

    @Test
    void ticketRegenerationRevokesOldTicketAndBlocksCheckedInTickets() {
        UUID studentId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        UUID hackId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        UUID activeId = UUID.randomUUID();
        UUID checkedInId = UUID.randomUUID();

        QrTicket active = QrTicket.builder()
                .id(activeId)
                .ticketCode("HT-OLD123")
                .tokenHash("old_hash")
                .tokenVersion(1)
                .registrationId(regId)
                .hackathonId(hackId)
                .studentId(studentId)
                .paymentTransactionId(txId)
                .status("ACTIVE")
                .build();

        when(ticketRepo.findByIdForUpdate(activeId)).thenReturn(Optional.of(active));
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        StudentTicketResponse regenerated = service.regenerateTicket(activeId, studentId);
        assertEquals("REVOKED", active.getStatus());
        assertEquals("ACTIVE", regenerated.status());
        assertNotEquals("HT-OLD123", regenerated.ticketCode());

        QrTicket checkedIn = QrTicket.builder()
                .id(checkedInId)
                .studentId(studentId)
                .status("CHECKED_IN")
                .build();
        when(ticketRepo.findByIdForUpdate(checkedInId)).thenReturn(Optional.of(checkedIn));

        ResponseStatusException conflict = assertThrows(ResponseStatusException.class,
                () -> service.regenerateTicket(checkedInId, studentId));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
    }

    @Test
    void checkpointScanValidatesAtomicallyChecksInAndRejectsDuplicateCheckIn() {
        UUID studentId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        UUID hackId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        UUID validatorUserId = UUID.randomUUID();
        UUID checkpointId = UUID.randomUUID();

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

        TicketScanRequest scanReq = new TicketScanRequest(rawToken, hackId, checkpointId);

        TicketScanResponse first = service.scanAndValidateTicket(scanReq, validatorUserId, true);
        assertTrue(first.valid());
        assertEquals("VALID", first.result());
        assertEquals("CHECKED_IN", ticket.getStatus());

        TicketScanResponse second = service.scanAndValidateTicket(scanReq, validatorUserId, true);
        assertFalse(second.valid());
        assertEquals("ALREADY_CHECKED_IN", second.result());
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
}