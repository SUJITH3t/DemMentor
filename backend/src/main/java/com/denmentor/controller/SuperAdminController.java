package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.admin.AdminDtos;
import com.denmentor.dto.subscription.SubscriptionDtos;
import com.denmentor.entity.ContactInquiry;
import com.denmentor.entity.PlatformSetting;
import com.denmentor.service.SuperAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class SuperAdminController {

    private final SuperAdminService superAdminService;

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<AdminDtos.PlatformOverviewResponse>> getOverview() {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getOverview()));
    }

    @GetMapping("/organizations")
    public ResponseEntity<ApiResponse<List<AdminDtos.DoctorOrganizationSummary>>> listOrganizations() {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.listDoctorOrganizations()));
    }

    @PatchMapping("/doctors/{doctorUserId}/status")
    public ResponseEntity<ApiResponse<Void>> updateDoctorStatus(
            @PathVariable UUID doctorUserId,
            @Valid @RequestBody AdminDtos.UpdateAccountStatusRequest request
    ) {
        superAdminService.updateDoctorAccountStatus(doctorUserId, request);
        return ResponseEntity.ok(ApiResponse.message("Doctor account status updated"));
    }

    @GetMapping("/plans")
    public ResponseEntity<ApiResponse<List<SubscriptionDtos.PlanResponse>>> listPlans() {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.listAllPlans()));
    }

    @PostMapping("/plans")
    public ResponseEntity<ApiResponse<SubscriptionDtos.PlanResponse>> createPlan(
            @Valid @RequestBody AdminDtos.UpsertPlanRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Subscription plan created", superAdminService.createPlan(request)));
    }

    @PutMapping("/plans/{planId}")
    public ResponseEntity<ApiResponse<SubscriptionDtos.PlanResponse>> updatePlan(
            @PathVariable UUID planId,
            @Valid @RequestBody AdminDtos.UpsertPlanRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Subscription plan updated", superAdminService.updatePlan(planId, request)));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<List<SubscriptionDtos.PaymentResponse>>> listPayments() {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.listAllPayments()));
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<List<PlatformSetting>>> listSettings() {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.listSettings()));
    }

    @PutMapping("/settings/{key}")
    public ResponseEntity<ApiResponse<PlatformSetting>> updateSetting(
            @PathVariable String key,
            @Valid @RequestBody AdminDtos.UpdateSettingRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Setting updated", superAdminService.updateSetting(key, request)));
    }

    @GetMapping("/inquiries")
    public ResponseEntity<ApiResponse<List<ContactInquiry>>> listInquiries() {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.listContactInquiries()));
    }

    @PatchMapping("/inquiries/{inquiryId}/status")
    public ResponseEntity<ApiResponse<ContactInquiry>> updateInquiryStatus(
            @PathVariable UUID inquiryId,
            @RequestParam String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.updateInquiryStatus(inquiryId, status)));
    }
}

