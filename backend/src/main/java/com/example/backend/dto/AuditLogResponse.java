package com.example.backend.dto;

import com.example.backend.entity.AuditLog;
import com.example.backend.entity.ContractStatus;
import java.time.LocalDateTime;

public class AuditLogResponse {

    private Long id;
    private Long contractId;
    private String contractNumber;
    private String action;
    private ContractStatus fromStatus;
    private ContractStatus toStatus;
    private String actorEmail;
    private String actorRole;
    private String details;
    private LocalDateTime timestamp;

    public static AuditLogResponse from(AuditLog log) {
        AuditLogResponse dto = new AuditLogResponse();
        dto.setId(log.getId());
        dto.setContractId(log.getContractIdRef());
        dto.setContractNumber(log.getContractNumber());
        dto.setAction(log.getAction());
        dto.setFromStatus(log.getFromStatus());
        dto.setToStatus(log.getToStatus());
        dto.setActorEmail(log.getActorEmail());
        dto.setActorRole(log.getActorRole());
        dto.setDetails(log.getDetails());
        dto.setTimestamp(log.getTimestamp());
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

    public String getContractNumber() {
        return contractNumber;
    }

    public void setContractNumber(String contractNumber) {
        this.contractNumber = contractNumber;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public ContractStatus getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(ContractStatus fromStatus) {
        this.fromStatus = fromStatus;
    }

    public ContractStatus getToStatus() {
        return toStatus;
    }

    public void setToStatus(ContractStatus toStatus) {
        this.toStatus = toStatus;
    }

    public String getActorEmail() {
        return actorEmail;
    }

    public void setActorEmail(String actorEmail) {
        this.actorEmail = actorEmail;
    }

    public String getActorRole() {
        return actorRole;
    }

    public void setActorRole(String actorRole) {
        this.actorRole = actorRole;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
