package com.hacktrack.payment.repository;

import com.hacktrack.payment.entity.TicketValidationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface TicketValidationLogRepository extends JpaRepository<TicketValidationLog, UUID> {
}