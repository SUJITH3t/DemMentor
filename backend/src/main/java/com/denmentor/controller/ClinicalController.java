package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.service.ClinicalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ClinicalController {

    private final ClinicalService clinicalService;

    @GetMapping("/treatments/catalog")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.TreatmentCatalogResponse>>> listCatalog() {
        return ResponseEntity.ok(ApiResponse.ok(clinicalService.listTreatmentCatalog()));
    }

    @PostMapping("/treatments/catalog")
    public ResponseEntity<ApiResponse<ClinicalDtos.TreatmentCatalogResponse>> createCatalogItem(
            @Valid @RequestBody ClinicalDtos.UpsertTreatmentCatalogRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Custom treatment added", clinicalService.createCustomTreatment(request)));
    }

    @GetMapping("/treatments/records")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.TreatmentRecordResponse>>> listRecords(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID patientId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(clinicalService.listTreatmentRecords(branchId, patientId)));
    }

    @PostMapping("/treatments/records")
    public ResponseEntity<ApiResponse<ClinicalDtos.TreatmentRecordResponse>> createRecord(
            @Valid @RequestBody ClinicalDtos.CreateTreatmentRecordRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Treatment record saved", clinicalService.createTreatmentRecord(request)));
    }

    @PatchMapping("/treatments/records/{recordId}/status")
    public ResponseEntity<ApiResponse<ClinicalDtos.TreatmentRecordResponse>> updateRecordStatus(
            @PathVariable UUID recordId,
            @RequestParam String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(clinicalService.updateTreatmentRecordStatus(recordId, status)));
    }

    @GetMapping("/medicines")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.MedicineResponse>>> listMedicines() {
        return ResponseEntity.ok(ApiResponse.ok(clinicalService.listMedicines()));
    }

    @GetMapping("/prescriptions")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.PrescriptionResponse>>> listPrescriptions(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID patientId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(clinicalService.listPrescriptions(branchId, patientId)));
    }

    @PostMapping("/prescriptions")
    public ResponseEntity<ApiResponse<ClinicalDtos.PrescriptionResponse>> createPrescription(
            @Valid @RequestBody ClinicalDtos.CreatePrescriptionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Prescription created", clinicalService.createPrescription(request)));
    }

    @GetMapping("/prescriptions/{prescriptionId}/pdf")
    public ResponseEntity<byte[]> downloadPrescriptionPdf(@PathVariable UUID prescriptionId) {
        byte[] pdf = clinicalService.generatePrescriptionPdf(prescriptionId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"prescription-" + prescriptionId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/follow-ups")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.FollowUpResponse>>> listFollowUps(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(clinicalService.listFollowUps(branchId, status)));
    }

    @PostMapping("/follow-ups")
    public ResponseEntity<ApiResponse<ClinicalDtos.FollowUpResponse>> createFollowUp(
            @Valid @RequestBody ClinicalDtos.CreateFollowUpRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Follow-up scheduled", clinicalService.createFollowUp(request)));
    }

    @PatchMapping("/follow-ups/{followUpId}/status")
    public ResponseEntity<ApiResponse<ClinicalDtos.FollowUpResponse>> updateFollowUpStatus(
            @PathVariable UUID followUpId,
            @RequestParam String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(clinicalService.updateFollowUpStatus(followUpId, status)));
    }

    @PostMapping("/follow-ups/{followUpId}/remind")
    public ResponseEntity<ApiResponse<ClinicalDtos.FollowUpResponse>> sendReminder(@PathVariable UUID followUpId) {
        return ResponseEntity.ok(ApiResponse.ok("Follow-up reminder sent", clinicalService.sendFollowUpReminder(followUpId)));
    }
}

