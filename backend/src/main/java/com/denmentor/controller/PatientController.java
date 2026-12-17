package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.patient.PatientDtos;
import com.denmentor.service.PatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<PatientDtos.PatientSummaryResponse>>> searchPatients(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(ApiResponse.ok(patientService.searchPatients(branchId, search)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PatientDtos.PatientSummaryResponse>> createPatient(
            @Valid @RequestBody PatientDtos.UpsertPatientRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Patient registered", patientService.createPatient(request)));
    }

    @PutMapping("/{patientId}")
    public ResponseEntity<ApiResponse<PatientDtos.PatientSummaryResponse>> updatePatient(
            @PathVariable UUID patientId,
            @Valid @RequestBody PatientDtos.UpsertPatientRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Patient updated", patientService.updatePatient(patientId, request)));
    }

    @DeleteMapping("/{patientId}")
    public ResponseEntity<ApiResponse<Void>> deletePatient(@PathVariable UUID patientId) {
        patientService.deletePatient(patientId);
        return ResponseEntity.ok(ApiResponse.message("Patient removed"));
    }

    @GetMapping("/{patientId}/profile")
    public ResponseEntity<ApiResponse<PatientDtos.PatientFullProfileResponse>> getProfile(@PathVariable UUID patientId) {
        return ResponseEntity.ok(ApiResponse.ok(patientService.getPatientProfile(patientId)));
    }

    @PutMapping("/{patientId}/medical-history")
    public ResponseEntity<ApiResponse<PatientDtos.MedicalHistoryResponse>> upsertMedicalHistory(
            @PathVariable UUID patientId,
            @RequestBody PatientDtos.UpsertMedicalHistoryRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Medical history saved",
                patientService.upsertMedicalHistory(patientId, request)));
    }

    @PostMapping("/{patientId}/dental-history")
    public ResponseEntity<ApiResponse<PatientDtos.DentalHistoryResponse>> addDentalHistory(
            @PathVariable UUID patientId,
            @Valid @RequestBody PatientDtos.CreateDentalHistoryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Dental history added", patientService.addDentalHistory(patientId, request)));
    }
}

