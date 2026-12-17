package com.denmentor.controller;

import com.denmentor.common.ApiResponse;
import com.denmentor.dto.clinical.ClinicalDtos;
import com.denmentor.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping("/patients/{patientId}/documents")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.DocumentResponse>>> listDocuments(@PathVariable UUID patientId) {
        return ResponseEntity.ok(ApiResponse.ok(documentService.listPatientDocuments(patientId)));
    }

    @PostMapping(value = "/patients/{patientId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ClinicalDtos.DocumentResponse>> uploadDocument(
            @PathVariable UUID patientId,
            @RequestParam UUID branchId,
            @RequestParam(required = false) UUID treatmentRecordId,
            @RequestParam(defaultValue = "REPORT") String category,
            @RequestParam String title,
            @RequestParam(required = false) String notes,
            @RequestParam(defaultValue = "false") boolean sharedWithPatient,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Document uploaded securely",
                documentService.uploadDocument(patientId, branchId, treatmentRecordId, category, title, notes, sharedWithPatient, file)));
    }

    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<byte[]> downloadDocument(@PathVariable UUID documentId) {
        DocumentService.FilePayload payload = documentService.downloadDocumentForClinic(documentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + payload.fileName() + "\"")
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .body(payload.bytes());
    }

    @GetMapping("/patients/{patientId}/xrays")
    public ResponseEntity<ApiResponse<List<ClinicalDtos.XrayResponse>>> listXrays(@PathVariable UUID patientId) {
        return ResponseEntity.ok(ApiResponse.ok(documentService.listPatientXrays(patientId)));
    }

    @PostMapping(value = "/patients/{patientId}/xrays", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ClinicalDtos.XrayResponse>> uploadXray(
            @PathVariable UUID patientId,
            @RequestParam UUID branchId,
            @RequestParam(required = false) UUID treatmentRecordId,
            @RequestParam(defaultValue = "IOPA") String xrayType,
            @RequestParam(required = false) String toothNumbers,
            @RequestParam String title,
            @RequestParam(required = false) String findings,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate takenAt,
            @RequestParam(defaultValue = "false") boolean sharedWithPatient,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("X-Ray uploaded securely",
                documentService.uploadXray(patientId, branchId, treatmentRecordId, xrayType, toothNumbers, title, findings, takenAt, sharedWithPatient, file)));
    }

    @GetMapping("/xrays/{xrayId}/download")
    public ResponseEntity<byte[]> downloadXray(@PathVariable UUID xrayId) {
        DocumentService.FilePayload payload = documentService.downloadXrayForClinic(xrayId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + payload.fileName() + "\"")
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .body(payload.bytes());
    }
}

