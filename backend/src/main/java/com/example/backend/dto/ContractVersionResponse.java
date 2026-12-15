package com.example.backend.dto;

import com.example.backend.entity.ContractVersion;
import java.time.LocalDateTime;

public class ContractVersionResponse {

    private Long id;
    private Long contractId;
    private Integer versionNumber;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private String notes;
    private UserSummary uploadedBy;
    private LocalDateTime uploadedAt;
    private String downloadUrl;

    public static ContractVersionResponse from(ContractVersion version) {
        ContractVersionResponse dto = new ContractVersionResponse();
        dto.setId(version.getId());
        dto.setContractId(version.getContract().getId());
        dto.setVersionNumber(version.getVersionNumber());
        dto.setFileName(version.getFileName());
        dto.setContentType(version.getContentType());
        dto.setFileSize(version.getFileSize());
        dto.setNotes(version.getNotes());
        dto.setUploadedBy(UserSummary.from(version.getUploadedBy()));
        dto.setUploadedAt(version.getUploadedAt());
        dto.setDownloadUrl("/api/contracts/" + version.getContract().getId() + "/documents/" + version.getId() + "/download");
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getContractId() {
        return contractId;
    }

    public void setContractId(Long contractId) {
        this.contractId = contractId;
    }

    public Integer getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(Integer versionNumber) {
        this.versionNumber = versionNumber;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public UserSummary getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(UserSummary uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }
}
