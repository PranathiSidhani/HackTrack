
package com.hacktrack.submissions;

import com.hacktrack.submissions.entity.SubmissionFile;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/submissions")
@RequiredArgsConstructor
public class SubmissionFileController {

    private final SubmissionFileService fileService;

    @PostMapping(
            value = "/{submissionId}/files",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<SubmissionFile> uploadFile(
            @PathVariable UUID submissionId,
            @RequestParam UUID studentId,
            @RequestParam("file") MultipartFile file
    ) throws IOException {

        SubmissionFile uploadedFile = fileService.uploadFile(
                submissionId,
                studentId,
                file
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(uploadedFile);
    }

    @GetMapping("/{submissionId}/files")
    public ResponseEntity<?> getSubmissionFiles(
            @PathVariable UUID submissionId,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) UUID organizerId
    ) {

        return ResponseEntity.ok(
                fileService.getSubmissionFiles(
                        submissionId,
                        studentId,
                        organizerId
                )
        );
    }

    @GetMapping("/files/{fileId}/download")
    public ResponseEntity<Resource> downloadFile(
            @PathVariable UUID fileId,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) UUID organizerId
    ) throws IOException {

        SubmissionFile metadata = fileService.getFileMetadata(
                fileId,
                studentId,
                organizerId
        );

        Resource resource = fileService.downloadFile(
                fileId,
                studentId,
                organizerId
        );

        String contentType = metadata.getContentType() != null
                ? metadata.getContentType()
                : MediaTypeFactory.getMediaType(resource)
                        .orElse(MediaType.APPLICATION_OCTET_STREAM)
                        .toString();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" +
                                metadata.getOriginalFilename() + "\""
                )
                .body(resource);
    }
}
