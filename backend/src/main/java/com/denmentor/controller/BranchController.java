package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.branch.BranchDtos;
import com.denmentor.entity.Permission;
import com.denmentor.service.BranchManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BranchController {

    private final BranchManagementService branchService;

    @GetMapping("/branches")
    public ResponseEntity<ApiResponse<List<BranchDtos.BranchResponse>>> listBranches() {
        return ResponseEntity.ok(ApiResponse.ok(branchService.listBranches()));
    }

    @PostMapping("/branches")
    public ResponseEntity<ApiResponse<BranchDtos.BranchResponse>> createBranch(
            @Valid @RequestBody BranchDtos.UpsertBranchRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Branch created", branchService.createBranch(request)));
    }

    @PutMapping("/branches/{branchId}")
    public ResponseEntity<ApiResponse<BranchDtos.BranchResponse>> updateBranch(
            @PathVariable UUID branchId,
            @Valid @RequestBody BranchDtos.UpsertBranchRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Branch updated", branchService.updateBranch(branchId, request)));
    }

    @DeleteMapping("/branches/{branchId}")
    public ResponseEntity<ApiResponse<Void>> deleteBranch(@PathVariable UUID branchId) {
        branchService.deleteBranch(branchId);
        return ResponseEntity.ok(ApiResponse.message("Branch deleted"));
    }

    @GetMapping("/permissions")
    public ResponseEntity<ApiResponse<List<Permission>>> listPermissions() {
        return ResponseEntity.ok(ApiResponse.ok(branchService.listPermissions()));
    }

    @GetMapping("/staff")
    public ResponseEntity<ApiResponse<List<BranchDtos.BranchStaffResponse>>> listStaff(
            @RequestParam(required = false) UUID branchId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(branchService.listStaff(branchId)));
    }

    @PostMapping("/staff")
    public ResponseEntity<ApiResponse<BranchDtos.BranchStaffResponse>> createStaff(
            @Valid @RequestBody BranchDtos.CreateStaffRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Staff member created", branchService.createStaff(request)));
    }

    @PatchMapping("/staff/{staffId}")
    public ResponseEntity<ApiResponse<BranchDtos.BranchStaffResponse>> updateStaff(
            @PathVariable UUID staffId,
            @RequestBody BranchDtos.UpdateStaffPermissionsRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Staff updated", branchService.updateStaff(staffId, request)));
    }

    @DeleteMapping("/staff/{staffId}")
    public ResponseEntity<ApiResponse<Void>> deleteStaff(@PathVariable UUID staffId) {
        branchService.deleteStaff(staffId);
        return ResponseEntity.ok(ApiResponse.message("Staff member removed"));
    }

    @GetMapping("/services")
    public ResponseEntity<ApiResponse<List<BranchDtos.DentalServiceResponse>>> listServices() {
        return ResponseEntity.ok(ApiResponse.ok(branchService.listOrganizationServices()));
    }

    @PostMapping("/services")
    public ResponseEntity<ApiResponse<BranchDtos.DentalServiceResponse>> createService(
            @Valid @RequestBody BranchDtos.UpsertDentalServiceRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Service created", branchService.createOrganizationService(request)));
    }

    @GetMapping("/branches/{branchId}/services")
    public ResponseEntity<ApiResponse<List<BranchDtos.BranchServiceResponse>>> listBranchServices(
            @PathVariable UUID branchId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(branchService.listBranchServices(branchId)));
    }

    @PutMapping("/branches/{branchId}/services")
    public ResponseEntity<ApiResponse<BranchDtos.BranchServiceResponse>> upsertBranchService(
            @PathVariable UUID branchId,
            @Valid @RequestBody BranchDtos.UpsertBranchServiceRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Branch service saved", branchService.upsertBranchService(branchId, request)));
    }
}

