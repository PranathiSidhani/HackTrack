package com.hacktrack.payment.repository;

import com.hacktrack.payment.entity.QrTicket;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QrTicketRepository extends JpaRepository<QrTicket, UUID> {
    Optional<QrTicket> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM QrTicket t WHERE t.tokenHash = :tokenHash")
    Optional<QrTicket> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM QrTicket t WHERE t.id = :id")
    Optional<QrTicket> findByIdForUpdate(@Param("id") UUID id);

    Optional<QrTicket> findFirstByRegistrationIdAndStudentIdAndStatusIn(UUID registrationId, UUID studentId, List<String> statuses);
    List<QrTicket> findByStudentIdOrderByCreatedAtDesc(UUID studentId);
    List<QrTicket> findByRegistrationIdOrderByCreatedAtAsc(UUID registrationId);

    java.util.Optional<com.hacktrack.payment.entity.QrTicket> findByTicketCode(String ticketCode);
}