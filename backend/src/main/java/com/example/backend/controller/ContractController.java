package com.example.backend.controller;

import com.example.backend.dto.AuditLogResponse;
import com.example.backend.dto.ContractRequest;
import com.example.backend.dto.ContractResponse;
import com.example.backend.dto.ContractStatsResponse;
import com.example.backend.dto.ContractTransitionRequest;
import com.example.backend.dto.ContractVersionResponse;
import com.example.backend.entity.ContractStatus;
import com.example.backend.service.AuditLogService;
import com.example.backend.service.ContractService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/contracts")
public class ContractController {

    private final ContractService contractService;
    private final AuditLogService auditLogService;

    public ContractController(ContractService contractService, AuditLogService auditLogService) {
        this.contractService = contractService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CREATOR', 'LEGAL_REVIEWER', 'SIGNATORY')")
    public ResponseEntity<List<ContractResponse>> listContracts(
            @RequestParam(required = false) ContractStatus status,
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(contractService.listContracts(status, vendorId, search));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('CREATOR', 'LEGAL_REVIEWER', 'SIGNATORY')")
    public ResponseEntity<ContractStatsResponse> getStats() {
        return ResponseEntity.ok(contractService.getStats());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CREATOR', 'LEGAL_REVIEWER', 'SIGNATORY')")
    public ResponseEntity<ContractResponse> getContract(@PathVariable Long id) {
        return ResponseEntity.ok(contractService.getContract(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<ContractResponse> createContract(
            @Valid @RequestBody ContractRequest request,
            Authentication authentication) {
        ContractResponse created = contractService.createContract(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<ContractResponse> updateContract(
            @PathVariable Long id,
            @Valid @RequestBody ContractRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(contractService.updateContract(id, request, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<Void> deleteContract(
            @PathVariable Long id,
            Authentication authentication) {
        contractService.deleteContract(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<ContractResponse> submitContract(
            @PathVariable Long id,
            @RequestBody(required = false) ContractTransitionRequest request,
            Authentication authentication) {
        String comments = request != null ? request.getComments() : null;
        return ResponseEntity.ok(contractService.submitContract(id, comments, authentication.getName()));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('LEGAL_REVIEWER')")
    public ResponseEntity<ContractResponse> approveContract(
            @PathVariable Long id,
            @RequestBody(required = false) ContractTransitionRequest request,
            Authentication authentication) {
        String comments = request != null ? request.getComments() : null;
        return ResponseEntity.ok(contractService.approveContract(id, comments, authentication.getName()));
    }

    @PostMapping("/{id}/request-changes")
    @PreAuthorize("hasRole('LEGAL_REVIEWER')")
    public ResponseEntity<ContractResponse> requestChanges(
            @PathVariable Long id,
            @RequestBody(required = false) ContractTransitionRequest request,
            Authentication authentication) {
        String comments = request != null ? request.getComments() : null;
        return ResponseEntity.ok(contractService.requestChanges(id, comments, authentication.getName()));
    }

    @PostMapping("/{id}/sign")
    @PreAuthorize("hasRole('SIGNATORY')")
    public ResponseEntity<ContractResponse> signContract(
            @PathVariable Long id,
            @RequestBody(required = false) ContractTransitionRequest request,
            Authentication authentication) {
        String comments = request != null ? request.getComments() : null;
        return ResponseEntity.ok(contractService.signContract(id, comments, authentication.getName()));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('SIGNATORY', 'CREATOR')")
    public ResponseEntity<ContractResponse> activateContract(
            @PathVariable Long id,
            @RequestBody(required = false) ContractTransitionRequest request,
            Authentication authentication) {
        String comments = request != null ? request.getComments() : null;
        return ResponseEntity.ok(contractService.activateContract(id, comments, authentication.getName()));
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('CREATOR', 'LEGAL_REVIEWER')")
    public ResponseEntity<ContractVersionResponse> uploadDocument(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "notes", required = false) String notes,
            Authentication authentication) {
        ContractVersionResponse uploaded = contractService.uploadDocument(
                id, file, notes, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(uploaded);
    }

    @GetMapping("/{id}/documents")
    @PreAuthorize("hasAnyRole('CREATOR', 'LEGAL_REVIEWER', 'SIGNATORY')")
    public ResponseEntity<List<ContractVersionResponse>> listDocuments(@PathVariable Long id) {
        return ResponseEntity.ok(contractService.listVersions(id));
    }

    @GetMapping("/{id}/documents/{versionId}/download")
    @PreAuthorize("hasAnyRole('CREATOR', 'LEGAL_REVIEWER', 'SIGNATORY')")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long id,
            @PathVariable Long versionId) {
        ContractService.DocumentDownload download = contractService.downloadDocument(id, versionId);
        MediaType mediaType = MediaType.parseMediaType(download.contentType());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(download.fileName()).build());
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(mediaType)
                .body(download.resource());
    }

    @GetMapping("/{id}/audit-logs")
    @PreAuthorize("hasAnyRole('CREATOR', 'LEGAL_REVIEWER', 'SIGNATORY')")
    public ResponseEntity<List<AuditLogResponse>> getContractAuditLogs(@PathVariable Long id) {
        contractService.getContract(id);
        return ResponseEntity.ok(auditLogService.getLogsForContract(id));
    }
}
