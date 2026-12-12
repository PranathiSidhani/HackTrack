package com.hacktrack.payment.repository;

import com.hacktrack.payment.entity.QrTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QrTicketRepository extends JpaRepository<QrTicket, UUID> {
    Optional<QrTicket> findByTokenHash(String tokenHash);
    Optional<QrTicket> findFirstByRegistrationIdAndStudentIdAndStatusIn(UUID registrationId, UUID studentId, List<String> statuses);
    List<QrTicket> findByStudentIdOrderByCreatedAtDesc(UUID studentId);
    List<QrTicket> findByRegistrationIdOrderByCreatedAtAsc(UUID registrationId);
}