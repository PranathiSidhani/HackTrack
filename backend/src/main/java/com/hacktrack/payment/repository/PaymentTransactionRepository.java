package com.hacktrack.payment.repository;

import com.hacktrack.payment.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {
    Optional<PaymentTransaction> findByRazorpayPaymentId(String razorpayPaymentId);
    List<PaymentTransaction> findByRegistrationIdOrderByCreatedAtDesc(UUID registrationId);
}