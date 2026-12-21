package com.hacktrack.payment.repository;

import com.hacktrack.payment.entity.PaymentOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, UUID> {
    Optional<PaymentOrder> findByRazorpayOrderId(String razorpayOrderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM PaymentOrder o WHERE o.razorpayOrderId = :razorpayOrderId")
    Optional<PaymentOrder> findByRazorpayOrderIdForUpdate(@Param("razorpayOrderId") String razorpayOrderId);

    Optional<PaymentOrder> findFirstByRegistrationIdAndStatus(UUID registrationId, String status);
    Optional<PaymentOrder> findFirstByRegistrationIdAndStatusOrderByCreatedAtDesc(UUID registrationId, String status);
    List<PaymentOrder> findByRegistrationIdOrderByCreatedAtDesc(UUID registrationId);
    List<PaymentOrder> findByInitiatedByStudentIdOrderByCreatedAtDesc(UUID studentId);
}