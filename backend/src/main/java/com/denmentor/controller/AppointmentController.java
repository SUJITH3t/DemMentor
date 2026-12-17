package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.appointment.AppointmentDtos;
import com.denmentor.service.AppointmentService;
import com.denmentor.service.DashboardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final DashboardService dashboardService;

    @GetMapping("/dashboard/summary")
    public ResponseEntity<ApiResponse<AppointmentDtos.DashboardSummaryResponse>> getDashboardSummary(
            @RequestParam(required = false) UUID branchId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getSummary(branchId)));
    }

    @GetMapping("/appointments")
    public ResponseEntity<ApiResponse<List<AppointmentDtos.AppointmentResponse>>> listAppointments(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(appointmentService.listAppointments(branchId, date, status)));
    }

    @PostMapping("/appointments")
    public ResponseEntity<ApiResponse<AppointmentDtos.AppointmentResponse>> createAppointment(
            @Valid @RequestBody AppointmentDtos.CreateAppointmentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Appointment booked", appointmentService.createAppointment(request)));
    }

    @PutMapping("/appointments/{appointmentId}")
    public ResponseEntity<ApiResponse<AppointmentDtos.AppointmentResponse>> updateAppointment(
            @PathVariable UUID appointmentId,
            @RequestBody AppointmentDtos.UpdateAppointmentRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment updated",
                appointmentService.updateAppointment(appointmentId, request)));
    }

    @PatchMapping("/appointments/{appointmentId}/status")
    public ResponseEntity<ApiResponse<AppointmentDtos.AppointmentResponse>> updateStatus(
            @PathVariable UUID appointmentId,
            @Valid @RequestBody AppointmentDtos.UpdateAppointmentStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment status updated",
                appointmentService.updateStatus(appointmentId, request)));
    }
}

