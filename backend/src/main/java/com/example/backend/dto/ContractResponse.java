package com.example.backend.dto;

import com.example.backend.entity.Contract;
import com.example.backend.entity.ContractStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ContractResponse {

    private Long id;
    private String contractNumber;
    private String title;
    private String description;
    private String contractType;
    private ContractStatus status;
    private BigDecimal contractValue;
    private String currency;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean autoRenew;
    private boolean editable;
    private VendorResponse vendor;
    private UserSummary createdBy;
    private UserSummary reviewedBy;
    private UserSummary signedBy;
    private LocalDateTime submittedAt;
    private LocalDateTime approvedAt;
    private LocalDateTime signedAt;
    private LocalDateTime activatedAt;
    private LocalDateTime expiredAt;
    private String reviewComments;
    private List<ContractVersionResponse> versions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ContractResponse from(Contract contract) {
        ContractResponse dto = new ContractResponse();
        dto.setId(contract.getId());
        dto.setContractNumber(contract.getContractNumber());
        dto.setTitle(contract.getTitle());
        dto.setDescription(contract.getDescription());
        dto.setContractType(contract.getContractType());
        dto.setStatus(contract.getStatus());
        dto.setContractValue(contract.getContractValue());
        dto.setCurrency(contract.getCurrency());
        dto.setStartDate(contract.getStartDate());
        dto.setEndDate(contract.getEndDate());
        dto.setAutoRenew(contract.isAutoRenew());
        dto.setEditable(!contract.getStatus().isLockedForEdits());
        dto.setVendor(VendorResponse.from(contract.getVendor()));
        dto.setCreatedBy(UserSummary.from(contract.getCreatedBy()));
        dto.setReviewedBy(UserSummary.from(contract.getReviewedBy()));
        dto.setSignedBy(UserSummary.from(contract.getSignedBy()));
        dto.setSubmittedAt(contract.getSubmittedAt());
        dto.setApprovedAt(contract.getApprovedAt());
        dto.setSignedAt(contract.getSignedAt());
        dto.setActivatedAt(contract.getActivatedAt());
        dto.setExpiredAt(contract.getExpiredAt());
        dto.setReviewComments(contract.getReviewComments());
        dto.setVersions(contract.getVersions() == null
                ? List.of()
                : contract.getVersions().stream().map(ContractVersionResponse::from).toList());
        dto.setCreatedAt(contract.getCreatedAt());
        dto.setUpdatedAt(contract.getUpdatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContractNumber() {
        return contractNumber;
    }

    public void setContractNumber(String contractNumber) {
        this.contractNumber = contractNumber;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getContractType() {
        return contractType;
    }

    public void setContractType(String contractType) {
        this.contractType = contractType;
    }

    public ContractStatus getStatus() {
        return status;
    }

    public void setStatus(ContractStatus status) {
        this.status = status;
    }

    public BigDecimal getContractValue() {
        return contractValue;
    }

    public void setContractValue(BigDecimal contractValue) {
        this.contractValue = contractValue;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public boolean isAutoRenew() {
        return autoRenew;
    }

    public void setAutoRenew(boolean autoRenew) {
        this.autoRenew = autoRenew;
    }

    public boolean isEditable() {
        return editable;
    }

    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    public VendorResponse getVendor() {
        return vendor;
    }

    public void setVendor(VendorResponse vendor) {
        this.vendor = vendor;
    }

    public UserSummary getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UserSummary createdBy) {
        this.createdBy = createdBy;
    }

    public UserSummary getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(UserSummary reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public UserSummary getSignedBy() {
        return signedBy;
    }

    public void setSignedBy(UserSummary signedBy) {
        this.signedBy = signedBy;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public LocalDateTime getSignedAt() {
        return signedAt;
    }

    public void setSignedAt(LocalDateTime signedAt) {
        this.signedAt = signedAt;
    }

    public LocalDateTime getActivatedAt() {
        return activatedAt;
    }

    public void setActivatedAt(LocalDateTime activatedAt) {
        this.activatedAt = activatedAt;
    }

    public LocalDateTime getExpiredAt() {
        return expiredAt;
    }

    public void setExpiredAt(LocalDateTime expiredAt) {
        this.expiredAt = expiredAt;
    }

    public String getReviewComments() {
        return reviewComments;
    }

    public void setReviewComments(String reviewComments) {
        this.reviewComments = reviewComments;
    }

    public List<ContractVersionResponse> getVersions() {
        return versions;
    }

    public void setVersions(List<ContractVersionResponse> versions) {
        this.versions = versions;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
