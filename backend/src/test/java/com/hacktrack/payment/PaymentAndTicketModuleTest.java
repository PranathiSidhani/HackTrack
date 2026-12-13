package com.hacktrack.payment;

import com.hacktrack.payment.controller.PaymentController;
import com.hacktrack.payment.controller.TicketController;
import com.hacktrack.payment.dto.PaymentTicketDtos.*;
import com.hacktrack.payment.entity.*;
import com.hacktrack.payment.repository.*;
import com.hacktrack.payment.security.CurrentUserResolver;
import com.hacktrack.payment.service.PaymentAndTicketService;
import com.hacktrack.payment.service.RazorpayGatewayClient;
import com.hacktrack.payment.util.PaymentCryptoUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentAndTicketModuleTest {

    @Mock private PaymentOrderRepository orderRepo;
    @Mock private PaymentTransactionRepository txRepo;
    @Mock private PaymentWebhookEventRepository webhookRepo;
    @Mock private QrTicketRepository ticketRepo;
    @Mock private TicketValidationLogRepository validationLogRepo;
    @Mock private HackTrackLookupRepository lookupRepo;
    @Mock private RazorpayGatewayClient razorpayGateway;
    @Mock private CurrentUserResolver currentUserResolver;

    private PaymentAndTicketService service;
    private PaymentController paymentController;
    private TicketController ticketController;

    private final UUID regId = UUID.randomUUID();
    private final UUID hackId = UUID.randomUUID();
    private final UUID teamId = UUID.randomUUID();
    private final UUID leaderId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID outsiderId = UUID.randomUUID();

    private static final String KEY_ID = "rzp_test_123";
    private static final String KEY_SECRET = "test_secret_abc";
    private static final String WEBHOOK_SECRET = "webhook_secret_xyz";
    private static final String TICKET_SECRET = "ticket_hmac_secret_123";

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        service = new PaymentAndTicketService(
                orderRepo, txRepo, webhookRepo, ticketRepo, validationLogRepo, lookupRepo, razorpayGateway, mapper
        );
        ReflectionTestUtils.setField(service, "razorpayKeyId", KEY_ID);
        ReflectionTestUtils.setField(service, "razorpayKeySecret", KEY_SECRET);
        ReflectionTestUtils.setField(service, "razorpayWebhookSecret", WEBHOOK_SECRET);
        ReflectionTestUtils.setField(service, "ticketHmacSecret", TICKET_SECRET);

        paymentController = new PaymentController(service, orderRepo, txRepo, lookupRepo, currentUserResolver);
        ticketController = new TicketController(ticketRepo, service, currentUserResolver);
    }

    private HackTrackLookupRepository.RegistrationPaymentContext sampleContext(String status) {
        return new HackTrackLookupRepository.RegistrationPaymentContext(
                regId, hackId, "HackTrack 2026", teamId, "Team Alpha", leaderId, status, new BigDecimal("500.00"), "INR"
        );
    }

    private Authentication studentAuth(UUID userId) {
        return new UsernamePasswordAuthenticationToken(
                userId.toString(), "N/A", List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );
    }

    @Test
    void createOrder_succeedsForTeamLeader() throws Exception {
        when(lookupRepo.findRegistrationContext(regId)).thenReturn(Optional.of(sampleContext("PENDING_PAYMENT")));
        when(orderRepo.findFirstByRegistrationIdAndStatus(regId, "PAID")).thenReturn(Optional.empty());
        when(razorpayGateway.createOrder(eq(50000L), eq("INR"), anyString(), eq(regId.toString())))
                .thenReturn(new RazorpayGatewayClient.GatewayOrder("order_rzp_001", 50000L, "INR"));
        when(orderRepo.save(any())).thenAnswer(inv -> {
            PaymentOrder o = inv.getArgument(0);
            o.setId(UUID.randomUUID());
            return o;
        });

        CreateOrderResponse resp = service.createOrder(regId, leaderId);

        assertEquals("order_rzp_001", resp.razorpayOrderId());
        assertEquals(50000L, resp.amountPaise());
        assertEquals("INR", resp.currency());
    }

    @Test
    void createOrder_forbiddenForNonLeader() {
        when(lookupRepo.findRegistrationContext(regId)).thenReturn(Optional.of(sampleContext("PENDING_PAYMENT")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createOrder(regId, memberId));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void verifyPayment_validSignature_confirmsRegistrationAndGeneratesTicketsForAllMembers() throws Exception {
        PaymentOrder order = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_rzp_001")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .build();

        String sig = PaymentCryptoUtil.hmacSha256Hex("order_rzp_001|pay_rzp_001", KEY_SECRET);

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_rzp_001")).thenReturn(Optional.of(order));
        when(razorpayGateway.fetchPayment("pay_rzp_001"))
                .thenReturn(new RazorpayGatewayClient.GatewayPayment("pay_rzp_001", "order_rzp_001", 50000L, "INR", "captured"));
        when(txRepo.findByRazorpayPaymentId("pay_rzp_001")).thenReturn(Optional.empty());
        when(txRepo.saveAndFlush(any())).thenAnswer(inv -> {
            PaymentTransaction tx = inv.getArgument(0);
            tx.setId(UUID.randomUUID());
            return tx;
        });
        when(lookupRepo.findRegistrationContext(regId)).thenReturn(Optional.of(sampleContext("CONFIRMED")));
        when(lookupRepo.findTeamMemberStudentIds(teamId)).thenReturn(List.of(leaderId, memberId));
        when(ticketRepo.findFirstByRegistrationIdAndStudentIdAndStatusIn(eq(regId), any(), anyList()))
                .thenReturn(Optional.empty());
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PaymentDetailsResponse res = service.verifyPayment(
                new VerifyPaymentRequest("order_rzp_001", "pay_rzp_001", sig), leaderId
        );

        assertEquals("PAID", res.status());
        verify(lookupRepo).markRegistrationConfirmed(regId);
        verify(ticketRepo, times(2)).save(any(QrTicket.class));
    }

    @Test
    void verifyPayment_invalidSignature_marksCreatedOrderFailed_butNeverOverwritesPaidOrder() {
        PaymentOrder createdOrder = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_rzp_002")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .build();

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_rzp_002")).thenReturn(Optional.of(createdOrder));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.verifyPayment(new VerifyPaymentRequest("order_rzp_002", "pay_bad", "bad_sig"), leaderId));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("FAILED", createdOrder.getStatus());

        // An already PAID order must remain PAID even if an invalid signature arrives later
        PaymentOrder paidOrder = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_rzp_paid")
                .amountPaise(50000L)
                .currency("INR")
                .status("PAID")
                .build();

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_rzp_paid")).thenReturn(Optional.of(paidOrder));
        when(txRepo.findByRegistrationIdOrderByCreatedAtDesc(regId)).thenReturn(List.of());

        PaymentDetailsResponse paidResp = service.verifyPayment(
                new VerifyPaymentRequest("order_rzp_paid", "pay_valid", "tampered_sig"), leaderId
        );
        assertEquals("PAID", paidResp.status());
        assertEquals("PAID", paidOrder.getStatus());
    }

    @Test
    void verifyPayment_amountMismatch_throwsBadRequest() throws Exception {
        PaymentOrder order = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_rzp_003")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .build();
        String sig = PaymentCryptoUtil.hmacSha256Hex("order_rzp_003|pay_rzp_003", KEY_SECRET);

        when(orderRepo.findByRazorpayOrderIdForUpdate("order_rzp_003")).thenReturn(Optional.of(order));
        when(razorpayGateway.fetchPayment("pay_rzp_003"))
                .thenReturn(new RazorpayGatewayClient.GatewayPayment("pay_rzp_003", "order_rzp_003", 100L, "INR", "captured"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.verifyPayment(new VerifyPaymentRequest("order_rzp_003", "pay_rzp_003", sig), leaderId));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("amount"));
    }

    @Test
    void webhook_validCapturedEvent_andDuplicateEventDeduplication() {
        String payload = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_wh_001",
                        "order_id": "order_wh_001",
                        "amount": 50000,
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;
        String sig = PaymentCryptoUtil.hmacSha256Hex(payload, WEBHOOK_SECRET);

        PaymentOrder order = PaymentOrder.builder()
                .id(UUID.randomUUID())
                .registrationId(regId)
                .initiatedByStudentId(leaderId)
                .razorpayOrderId("order_wh_001")
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .build();

        when(webhookRepo.existsByEventId("evt_001")).thenReturn(false).thenReturn(true);
        when(orderRepo.findByRazorpayOrderIdForUpdate("order_wh_001")).thenReturn(Optional.of(order));
        when(txRepo.findByRazorpayPaymentId("pay_wh_001")).thenReturn(Optional.empty());
        when(txRepo.saveAndFlush(any())).thenAnswer(inv -> {
            PaymentTransaction tx = inv.getArgument(0);
            tx.setId(UUID.randomUUID());
            return tx;
        });
        when(lookupRepo.findRegistrationContext(regId)).thenReturn(Optional.of(sampleContext("CONFIRMED")));
        when(lookupRepo.findTeamMemberStudentIds(teamId)).thenReturn(List.of(leaderId));
        when(ticketRepo.findFirstByRegistrationIdAndStudentIdAndStatusIn(eq(regId), eq(leaderId), anyList()))
                .thenReturn(Optional.empty());
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // First call processes webhook
        service.processWebhook(payload, sig, "evt_001");
        assertEquals("PAID", order.getStatus());
        verify(ticketRepo, times(1)).save(any(QrTicket.class));

        // Second duplicate call with same eventId is safely ignored
        service.processWebhook(payload, sig, "evt_001");
        verify(ticketRepo, times(1)).save(any(QrTicket.class));
    }

    @Test
    void webhook_concurrentDuplicateEventId_handledSafely() {
        String payload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_1\",\"order_id\":\"ord_1\",\"amount\":50000,\"currency\":\"INR\"}}}}";
        String sig = PaymentCryptoUtil.hmacSha256Hex(payload, WEBHOOK_SECRET);

        when(webhookRepo.existsByEventId("evt_race")).thenReturn(false);
        when(webhookRepo.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertDoesNotThrow(() -> service.processWebhook(payload, sig, "evt_race"));
        verify(orderRepo, never()).findByRazorpayOrderIdForUpdate(any());
    }

    @Test
    void getPaymentsByRegistration_deniesOutsider_andAllowsTeamMember() {
        Authentication outsiderAuth = studentAuth(UUID.randomUUID());
        when(currentUserResolver.resolveStudentId(outsiderAuth)).thenReturn(outsiderId);
        when(lookupRepo.isStudentInRegistrationTeam(regId, outsiderId)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> paymentController.getPaymentsByRegistration(regId, outsiderAuth));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());

        Authentication memberAuth = studentAuth(UUID.randomUUID());
        when(currentUserResolver.resolveStudentId(memberAuth)).thenReturn(memberId);
        when(lookupRepo.isStudentInRegistrationTeam(regId, memberId)).thenReturn(true);
        when(orderRepo.findByRegistrationIdOrderByCreatedAtDesc(regId)).thenReturn(List.of());

        var okResp = paymentController.getPaymentsByRegistration(regId, memberAuth);
        assertEquals(HttpStatus.OK, okResp.getStatusCode());
    }

    @Test
    void regenerateTicket_revokesOldTicketAndCreatesIncrementedVersion() {
        UUID ticketId = UUID.randomUUID();
        QrTicket existing = QrTicket.builder()
                .id(ticketId)
                .ticketCode("HT-OLD12345")
                .tokenHash("old_hash")
                .tokenVersion(1)
                .registrationId(regId)
                .hackathonId(hackId)
                .studentId(memberId)
                .paymentTransactionId(UUID.randomUUID())
                .status("ACTIVE")
                .createdAt(Instant.now())
                .build();

        when(ticketRepo.findById(ticketId)).thenReturn(Optional.of(existing));
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        StudentTicketResponse regenerated = service.regenerateTicket(ticketId, memberId);

        assertEquals("REVOKED", existing.getStatus());
        assertEquals("ACTIVE", regenerated.status());
        assertNotEquals("HT-OLD12345", regenerated.ticketCode());

        ArgumentCaptor<QrTicket> captor = ArgumentCaptor.forClass(QrTicket.class);
        verify(ticketRepo, times(2)).save(captor.capture());
        assertEquals(2, captor.getAllValues().get(1).getTokenVersion());
    }
}