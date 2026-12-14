
package com.hacktrack.submissions.repository;

import com.hacktrack.submissions.entity.SubmissionFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SubmissionFileRepository
        extends JpaRepository<SubmissionFile, UUID> {

    List<SubmissionFile> findBySubmissionId(UUID submissionId);
}
