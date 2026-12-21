
package com.hacktrack.evaluation.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class SubmissionLookupRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public record SubmissionDetails(
            UUID id,
            UUID teamId,
            UUID hackathonId,
            UUID roundId,
            String status
    ) {}

    public Optional<SubmissionDetails> findSubmissionDetails(
            UUID submissionId) {

        Object result = entityManager.createNativeQuery("""
                SELECT id, team_id, hackathon_id, round_id, status
                FROM submissions
                WHERE id = :submissionId
                """)
                .setParameter("submissionId", submissionId)
                .getResultList();

        if (!(result instanceof List<?> rows) || rows.isEmpty()) {
            return Optional.empty();
        }

        if (!(rows.get(0) instanceof Object[] row)) {
            throw new IllegalStateException(
                    "Unexpected submission query result");
        }

        return Optional.of(new SubmissionDetails(
                (UUID) row[0],
                (UUID) row[1],
                (UUID) row[2],
                (UUID) row[3],
                (String) row[4]
        ));
    }
}
