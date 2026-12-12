
package com.hacktrack.attendance.controller;

import com.hacktrack.attendance.dto.CreateCheckpointRequest;
import com.hacktrack.attendance.entity.AttendanceCheckpoint;
import com.hacktrack.attendance.entity.AttendanceRecord;
import com.hacktrack.attendance.repository.AttendanceCheckpointRepository;
import com.hacktrack.attendance.repository.AttendanceRecordRepository;
import com.hacktrack.attendance.service.AttendanceCheckpointService;
import com.hacktrack.attendance.service.AttendanceHistoryService;
import com.hacktrack.attendance.service.AttendanceService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {

    private final AttendanceCheckpointRepository checkpointRepository;
    private final AttendanceRecordRepository recordRepository;
    private final AttendanceCheckpointService checkpointService;
    private final AttendanceService attendanceService;
    private final AttendanceHistoryService historyService;

    public AttendanceController(
            AttendanceCheckpointRepository checkpointRepository,
            AttendanceRecordRepository recordRepository,
            AttendanceCheckpointService checkpointService,
            AttendanceService attendanceService,
            AttendanceHistoryService historyService) {

        this.checkpointRepository = checkpointRepository;
        this.recordRepository = recordRepository;
        this.checkpointService = checkpointService;
        this.attendanceService = attendanceService;
        this.historyService = historyService;
    }

    @GetMapping("/status")
    public String getAttendanceStatus() {
        return "Attendance module is running";
    }

    @GetMapping("/checkpoints/hackathon/{hackathonId}")
    public List<AttendanceCheckpoint> getHackathonCheckpoints(
            @PathVariable UUID hackathonId) {
        return checkpointRepository.findByHackathonId(hackathonId);
    }

    @GetMapping("/checkpoints/hackathon/{hackathonId}/active")
    public List<AttendanceCheckpoint> getActiveCheckpoints(
            @PathVariable UUID hackathonId) {
        return checkpointRepository.findByHackathonIdAndStatus(
                hackathonId, "ACTIVE");
    }

    @PostMapping("/checkpoints")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceCheckpoint createCheckpoint(
            @Valid @RequestBody CreateCheckpointRequest request) {
        return checkpointService.createCheckpoint(request);
    }

    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceRecord checkIn(
            @RequestParam UUID ticketId,
            @RequestParam UUID studentId,
            @RequestParam UUID checkpointId,
            @RequestParam UUID verifiedBy) {
        return attendanceService.markAttendance(
                ticketId, studentId, checkpointId, "CHECK_IN", verifiedBy);
    }

    @PostMapping("/check-out")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceRecord checkOut(
            @RequestParam UUID ticketId,
            @RequestParam UUID studentId,
            @RequestParam UUID checkpointId,
            @RequestParam UUID verifiedBy) {
        return attendanceService.markAttendance(
                ticketId, studentId, checkpointId, "CHECK_OUT", verifiedBy);
    }

    @GetMapping("/checkpoint/{checkpointId}/records")
    public List<AttendanceRecord> getCheckpointAttendance(
            @PathVariable UUID checkpointId) {
        return historyService.getCheckpointAttendance(checkpointId);
    }

    @GetMapping("/ticket/{ticketId}/history")
    public List<AttendanceRecord> getStudentAttendanceHistory(
            @PathVariable UUID ticketId) {
        return historyService.getStudentAttendance(ticketId);
    }

    @GetMapping("/verified-by/{organizerId}")
    public List<AttendanceRecord> getVerifiedAttendance(
            @PathVariable UUID organizerId) {
        return historyService.getVerifiedAttendance(organizerId);
    }
}
