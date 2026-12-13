
package com.hacktrack.attendance.service;

import java.util.UUID;

public interface TicketVerificationService {

    void verifyTicket(
            UUID ticketId,
            UUID authenticatedStudentId,
            UUID hackathonId
    );
}
