package com.hacktrack.payment.repository;

import com.hacktrack.payment.entity.PaymentOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, UUID> {
    Optional<PaymentOrder> findByRazorpayOrderId(String razorpayOrderId);
    Optional<PaymentOrder> findFirstByRegistrationIdAndStatus(UUID registrationId, String status);
    List<PaymentOrder> findByRegistrationIdOrderByCreatedAtDesc(UUID registrationId);
    List<PaymentOrder> findByInitiatedByStudentIdOrderByCreatedAtDesc(UUID studentId);
}