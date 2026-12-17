package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.dto.patientportal.PatientPortalDtos;
import com.denmentor.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ClinicalDtos.NotificationResponse>>> listMine() {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.listMyNotifications()));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(@PathVariable UUID notificationId) {
        notificationService.markAsRead(notificationId);
        return ResponseEntity.ok(ApiResponse.message("Notification marked as read"));
    }

    @PostMapping("/device-token")
    public ResponseEntity<ApiResponse<Void>> registerDeviceToken(
            @Valid @RequestBody PatientPortalDtos.RegisterDeviceTokenRequest request
    ) {
        notificationService.registerDeviceToken(request.getDeviceToken(), request.getPlatform());
        return ResponseEntity.ok(ApiResponse.message("Device token registered"));
    }
}

