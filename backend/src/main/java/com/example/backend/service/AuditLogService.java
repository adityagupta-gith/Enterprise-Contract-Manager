package com.example.backend.service;

import com.example.backend.dto.AuditLogResponse;
import com.example.backend.entity.AuditLog;
import com.example.backend.entity.Contract;
import com.example.backend.entity.ContractStatus;
import com.example.backend.entity.User;
import com.example.backend.repository.AuditLogRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void recordAction(
            Contract contract,
            String action,
            ContractStatus fromStatus,
            ContractStatus toStatus,
            User actor,
            String details) {
        AuditLog log = new AuditLog();
        log.setContract(contract);
        log.setAction(action);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setActorEmail(actor != null ? actor.getEmail() : "system@contractmanager.local");
        log.setActorRole(actor != null ? actor.getRole().name() : "SYSTEM");
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    @Transactional
    public void recordDeletion(
            Long contractId,
            String contractNumber,
            ContractStatus fromStatus,
            User actor,
            String details) {
        AuditLog log = new AuditLog();
        log.setContract(null);
        log.setContractIdRef(contractId);
        log.setContractNumber(contractNumber);
        log.setAction("CONTRACT_DELETED");
        log.setFromStatus(fromStatus);
        log.setToStatus(null);
        log.setActorEmail(actor != null ? actor.getEmail() : "system@contractmanager.local");
        log.setActorRole(actor != null ? actor.getRole().name() : "SYSTEM");
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    @Transactional
    public void recordSystemAction(
            Contract contract,
            String action,
            ContractStatus fromStatus,
            ContractStatus toStatus,
            String details) {
        recordAction(contract, action, fromStatus, toStatus, null, details);
    }

    @Transactional
    public void detachContractFromLogs(Long contractId) {
        List<AuditLog> logs = auditLogRepository.findByContractIdRefOrderByTimestampDesc(contractId);
        for (AuditLog log : logs) {
            log.setContract(null);
        }
        auditLogRepository.saveAll(logs);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getLogsForContract(Long contractId) {
        return auditLogRepository.findByContractIdRefOrderByTimestampDesc(contractId)
                .stream()
                .map(AuditLogResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAllLogs() {
        return auditLogRepository.findAllByOrderByTimestampDesc()
                .stream()
                .map(AuditLogResponse::from)
                .toList();
    }
}
