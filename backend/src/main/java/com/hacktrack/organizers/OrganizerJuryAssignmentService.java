package com.hacktrack.organizers;

import com.hacktrack.jury.entity.JuryAssignment;
import com.hacktrack.jury.repository.JuryAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrganizerJuryAssignmentService {

    private final JuryAssignmentRepository assignmentRepository;

    @Transactional(readOnly = true)
    public List<JuryAssignment> getOrganizerAssignments(UUID organizerId) {
        return assignmentRepository.findByOrganizerId(organizerId);
    }
}