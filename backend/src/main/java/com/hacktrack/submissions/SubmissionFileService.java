
package com.hacktrack.submissions;

import com.hacktrack.hackathons.entity.Hackathon;
import com.hacktrack.hackathons.repository.HackathonRepository;
import com.hacktrack.submissions.entity.Submission;
import com.hacktrack.submissions.entity.SubmissionFile;
import com.hacktrack.submissions.entity.SubmissionStatus;
import com.hacktrack.submissions.repository.SubmissionFileRepository;
import com.hacktrack.submissions.repository.SubmissionRepository;
import com.hacktrack.teams.repository.TeamMemberRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
@RequiredArgsConstructor
public class SubmissionFileService {

    private final SubmissionRepository submissionRepository;
    private final SubmissionFileRepository fileRepository;
    private final TeamMemberRepository memberRepository;
    private final HackathonRepository hackathonRepository;

    @Value("${hacktrack.upload.directory}")
    private String uploadDirectory;

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "zip", "txt", "png", "jpg", "jpeg",
            "doc", "docx", "ppt", "pptx"
    );

    public SubmissionFile uploadFile(
            UUID submissionId,
            UUID studentId,
            MultipartFile file) throws IOException {

        Submission submission = getSubmission(submissionId);

        if (!memberRepository.findByTeamIdAndStudentId(
                submission.getTeamId(), studentId).isPresent()) {
            throw new SecurityException(
                    "Only team members can upload files");
        }

        if (submission.getStatus() != SubmissionStatus.DRAFT) {
            throw new IllegalStateException(
                    "Files cannot be uploaded after submission");
        }

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size cannot exceed 10 MB");
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()
                || originalFilename.contains("/")
                || originalFilename.contains("\\")
                || originalFilename.contains("..")) {
            throw new IllegalArgumentException("Invalid filename");
        }

        int dotIndex = originalFilename.lastIndexOf('.');

        if (dotIndex <= 0 || dotIndex == originalFilename.length() - 1) {
            throw new IllegalArgumentException(
                    "File must have a valid extension");
        }

        String extension = originalFilename
                .substring(dotIndex + 1)
                .toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "File type is not allowed");
        }

        byte[] fileBytes = file.getBytes();

        validateFileContent(fileBytes, extension);

        String storageKey = UUID.randomUUID() + "." + extension;

        Path directory = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(directory);

        Path destination = directory.resolve(storageKey).normalize();

        if (!destination.startsWith(directory)) {
            throw new IllegalArgumentException("Invalid storage path");
        }

        try {
            Files.write(
                    destination,
                    fileBytes,
                    StandardOpenOption.CREATE_NEW
            );

            SubmissionFile metadata = new SubmissionFile();

            metadata.setSubmissionId(submissionId);
            metadata.setUploadedByStudentId(studentId);
            metadata.setOriginalFilename(originalFilename);
            metadata.setStorageKey(storageKey);
            metadata.setContentType(file.getContentType());
            metadata.setFileSizeBytes(file.getSize());

            return fileRepository.save(metadata);

        } catch (IOException | RuntimeException exception) {

            Files.deleteIfExists(destination);

            throw exception;
        }
    }

    private void validateFileContent(
            byte[] data,
            String extension) {

        boolean valid = switch (extension) {

            case "pdf" -> startsWith(data,
                    new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D});

            case "png" -> startsWith(data,
                    new byte[]{
                            (byte) 0x89, 0x50, 0x4E, 0x47,
                            0x0D, 0x0A, 0x1A, 0x0A
                    });

            case "jpg", "jpeg" -> startsWith(data,
                    new byte[]{
                            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF
                    });

            case "doc", "ppt" -> startsWith(data,
                    new byte[]{
                            (byte) 0xD0, (byte) 0xCF, 0x11,
                            (byte) 0xE0, (byte) 0xA1, (byte) 0xB1,
                            0x1A, (byte) 0xE1
                    });

            case "zip" -> isZipFile(data);

            case "docx" -> isOfficeZipFile(
                    data, "[Content_Types].xml", "word/document.xml");

            case "pptx" -> isOfficeZipFile(
                    data, "[Content_Types].xml", "ppt/presentation.xml");

            case "txt" -> isValidUtf8(data);

            default -> false;
        };

        if (!valid) {
            throw new IllegalArgumentException(
                    "File content does not match its extension");
        }
    }

    private boolean startsWith(byte[] data, byte[] signature) {

        if (data.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if (data[i] != signature[i]) {
                return false;
            }
        }

        return true;
    }

    private boolean isZipFile(byte[] data) {

        return data.length >= 4
                && data[0] == 0x50
                && data[1] == 0x4B
                && (data[2] == 0x03 || data[2] == 0x05
                || data[2] == 0x07)
                && (data[3] == 0x04 || data[3] == 0x06
                || data[3] == 0x08);
    }

    private boolean isOfficeZipFile(
            byte[] data,
            String requiredFile1,
            String requiredFile2) {

        if (!isZipFile(data)) {
            return false;
        }

        boolean foundFile1 = false;
        boolean foundFile2 = false;

        try (ZipInputStream zip = new ZipInputStream(
                new ByteArrayInputStream(data))) {

            ZipEntry entry;

            while ((entry = zip.getNextEntry()) != null) {

                String name = entry.getName();

                if (name.equals(requiredFile1)) {
                    foundFile1 = true;
                }

                if (name.equals(requiredFile2)) {
                    foundFile2 = true;
                }

                zip.closeEntry();
            }

        } catch (IOException exception) {
            return false;
        }

        return foundFile1 && foundFile2;
    }

    private boolean isValidUtf8(byte[] data) {

        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(data));

            return true;

        } catch (CharacterCodingException exception) {
            return false;
        }
    }

    public List<SubmissionFile> getSubmissionFiles(
            UUID submissionId,
            UUID studentId,
            UUID organizerId) {

        Submission submission = getSubmission(submissionId);

        verifyAccess(submission, studentId, organizerId);

        return fileRepository.findBySubmissionId(submissionId);
    }

    public SubmissionFile getFileMetadata(
            UUID fileId,
            UUID studentId,
            UUID organizerId) {

        SubmissionFile metadata = fileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "File not found"));

        Submission submission = getSubmission(metadata.getSubmissionId());

        verifyAccess(submission, studentId, organizerId);

        return metadata;
    }

    public Resource downloadFile(
            UUID fileId,
            UUID studentId,
            UUID organizerId) throws IOException {

        SubmissionFile metadata = getFileMetadata(
                fileId, studentId, organizerId);

        Path directory = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();

        Path filePath = directory.resolve(metadata.getStorageKey())
                .normalize();

        if (!filePath.startsWith(directory)) {
            throw new SecurityException("Invalid file path");
        }

        Resource resource = new UrlResource(filePath.toUri());

        if (!resource.exists() || !resource.isReadable()) {
            throw new IllegalArgumentException(
                    "Stored file not found");
        }

        return resource;
    }

    private Submission getSubmission(UUID submissionId) {

        return submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Submission not found"));
    }

    private void verifyAccess(
            Submission submission,
            UUID studentId,
            UUID organizerId) {

        boolean isTeamMember = studentId != null
                && memberRepository.findByTeamIdAndStudentId(
                        submission.getTeamId(), studentId).isPresent();

        boolean isOrganizer = false;

        if (organizerId != null) {

            Hackathon hackathon = hackathonRepository
                    .findById(submission.getHackathonId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Hackathon not found"));

            isOrganizer = organizerId.equals(hackathon.getCreatedBy());
        }

        if (!isTeamMember && !isOrganizer) {
            throw new SecurityException(
                    "You are not authorized to access these files");
        }
    }
}
