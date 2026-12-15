package com.hacktrack.payment;

import com.hacktrack.payment.entity.PaymentOrder;
import com.hacktrack.payment.entity.PaymentTransaction;
import com.hacktrack.payment.entity.QrTicket;
import com.hacktrack.payment.repository.PaymentOrderRepository;
import com.hacktrack.payment.repository.PaymentTransactionRepository;
import com.hacktrack.payment.repository.QrTicketRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL}")
@Transactional
class PaymentDatabaseIntegrationTest {

    @Autowired
    private PaymentOrderRepository paymentOrderRepository;

    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;

    @Autowired
    private QrTicketRepository qrTicketRepository;

    @Test
    void persistsAndQueriesPaymentOrderWithChar3CurrencyInPostgres() {
        UUID registrationId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        String razorpayOrderId = "order_pg_" + UUID.randomUUID().toString().substring(0, 12);

        PaymentOrder order = PaymentOrder.builder()
                .registrationId(registrationId)
                .initiatedByStudentId(studentId)
                .razorpayOrderId(razorpayOrderId)
                .amountPaise(50000L)
                .currency("INR")
                .status("CREATED")
                .receipt("rcpt_" + UUID.randomUUID().toString().substring(0, 12))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        PaymentOrder saved = paymentOrderRepository.saveAndFlush(order);

        assertThat(saved.getId()).isNotNull();
        assertThat(paymentOrderRepository.findByRazorpayOrderId(razorpayOrderId))
                .isPresent()
                .get()
                .satisfies(found -> {
                    assertThat(found.getRegistrationId()).isEqualTo(registrationId);
                    assertThat(found.getCurrency().trim()).isEqualTo("INR");
                    assertThat(found.getStatus()).isEqualTo("CREATED");
                });
    }

    @Test
    void persistsCapturedTransactionAndIssuedQrTicketInPostgres() {
        UUID registrationId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID hackathonId = UUID.randomUUID();
        String razorpayOrderId = "order_pg_" + UUID.randomUUID().toString().substring(0, 12);
        String razorpayPaymentId = "pay_pg_" + UUID.randomUUID().toString().substring(0, 12);

        PaymentOrder savedOrder = paymentOrderRepository.saveAndFlush(
                PaymentOrder.builder()
                        .registrationId(registrationId)
                        .initiatedByStudentId(studentId)
                        .razorpayOrderId(razorpayOrderId)
                        .amountPaise(75000L)
                        .currency("INR")
                        .status("PAID")
                        .receipt("rcpt_" + UUID.randomUUID().toString().substring(0, 12))
                        .createdAt(Instant.now())
                        .updatedAt(Instant.now())
                        .build()
        );

        PaymentTransaction savedTx = paymentTransactionRepository.saveAndFlush(
                PaymentTransaction.builder()
                        .paymentOrderId(savedOrder.getId())
                        .registrationId(registrationId)
                        .razorpayPaymentId(razorpayPaymentId)
                        .razorpayOrderId(razorpayOrderId)
                        .razorpaySignature("sig_test_verified")
                        .amountPaise(75000L)
                        .currency("INR")
                        .status("CAPTURED")
                        .verifiedVia("VERIFY_ENDPOINT")
                        .createdAt(Instant.now())
                        .build()
        );

        String ticketCode = "HT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String tokenHash = "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2";
        QrTicket savedTicket = qrTicketRepository.saveAndFlush(
                QrTicket.builder()
                        .ticketCode(ticketCode)
                        .tokenHash(tokenHash)
                        .tokenVersion(1)
                        .registrationId(registrationId)
                        .hackathonId(hackathonId)
                        .studentId(studentId)
                        .paymentTransactionId(savedTx.getId())
                        .status("ACTIVE")
                        .createdAt(Instant.now())
                        .build()
        );

        assertThat(savedTx.getId()).isNotNull();
        assertThat(savedTicket.getId()).isNotNull();
        assertThat(qrTicketRepository.findByTokenHash(tokenHash))
                .isPresent()
                .get()
                .satisfies(found -> {
                    assertThat(found.getTicketCode()).isEqualTo(ticketCode);
                    assertThat(found.getPaymentTransactionId()).isEqualTo(savedTx.getId());
                    assertThat(found.getStatus()).isEqualTo("ACTIVE");
                });
    }
}