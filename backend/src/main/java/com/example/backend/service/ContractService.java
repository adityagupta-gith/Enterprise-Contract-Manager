package com.example.backend.service;

import com.example.backend.dto.ContractRequest;
import com.example.backend.dto.ContractResponse;
import com.example.backend.dto.ContractStatsResponse;
import com.example.backend.dto.ContractVersionResponse;
import com.example.backend.entity.Contract;
import com.example.backend.entity.ContractStatus;
import com.example.backend.entity.ContractVersion;
import com.example.backend.entity.User;
import com.example.backend.entity.Vendor;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.InvalidStateTransitionException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.repository.ContractRepository;
import com.example.backend.repository.ContractVersionRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.repository.VendorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ContractService {

    private final ContractRepository contractRepository;
    private final ContractVersionRepository contractVersionRepository;
    private final VendorRepository vendorRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final FileStorageService fileStorageService;

    public ContractService(
            ContractRepository contractRepository,
            ContractVersionRepository contractVersionRepository,
            VendorRepository vendorRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            FileStorageService fileStorageService) {
        this.contractRepository = contractRepository;
        this.contractVersionRepository = contractVersionRepository;
        this.vendorRepository = vendorRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public List<ContractResponse> listContracts(ContractStatus status, Long vendorId, String search) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        return contractRepository.searchContracts(status, vendorId, normalizedSearch)
                .stream()
                .map(ContractResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ContractResponse getContract(Long id) {
        Contract contract = findContractById(id);
        return ContractResponse.from(contract);
    }

    @Transactional
    public ContractResponse createContract(ContractRequest request, String actorEmail) {
        validateDates(request.getStartDate(), request.getEndDate());

        Vendor vendor = vendorRepository.findById(request.getVendorId())
                .orElseThrow(() -> new ResourceNotFoundException("Vendor not found with id: " + request.getVendorId()));
        User actor = findUserByEmail(actorEmail);

        String contractNumber = resolveContractNumber(request.getContractNumber());

        Contract contract = new Contract();
        contract.setContractNumber(contractNumber);
        contract.setTitle(request.getTitle().trim());
        contract.setDescription(request.getDescription());
        contract.setContractType(request.getContractType().trim());
        contract.setStatus(ContractStatus.DRAFT);
        contract.setContractValue(request.getContractValue());
        contract.setCurrency(request.getCurrency() != null && !request.getCurrency().isBlank()
                ? request.getCurrency().trim().toUpperCase()
                : "USD");
        contract.setStartDate(request.getStartDate());
        contract.setEndDate(request.getEndDate());
        contract.setAutoRenew(request.isAutoRenew());
        contract.setVendor(vendor);
        contract.setCreatedBy(actor);

        Contract saved = contractRepository.save(contract);
        auditLogService.recordAction(
                saved,
                "CONTRACT_CREATED",
                null,
                ContractStatus.DRAFT,
                actor,
                "Created contract '" + saved.getTitle() + "' (" + saved.getContractNumber() + ")"
        );
        return ContractResponse.from(saved);
    }

    @Transactional
    public ContractResponse updateContract(Long id, ContractRequest request, String actorEmail) {
        Contract contract = findContractById(id);
        assertEditable(contract);
        validateDates(request.getStartDate(), request.getEndDate());

        Vendor vendor = vendorRepository.findById(request.getVendorId())
                .orElseThrow(() -> new ResourceNotFoundException("Vendor not found with id: " + request.getVendorId()));
        User actor = findUserByEmail(actorEmail);

        if (request.getContractNumber() != null && !request.getContractNumber().isBlank()) {
            String requestedNumber = request.getContractNumber().trim();
            if (!requestedNumber.equals(contract.getContractNumber())
                    && contractRepository.existsByContractNumber(requestedNumber)) {
                throw new BadRequestException("Contract number already exists: " + requestedNumber);
            }
            contract.setContractNumber(requestedNumber);
        }

        contract.setTitle(request.getTitle().trim());
        contract.setDescription(request.getDescription());
        contract.setContractType(request.getContractType().trim());
        contract.setContractValue(request.getContractValue());
        if (request.getCurrency() != null && !request.getCurrency().isBlank()) {
            contract.setCurrency(request.getCurrency().trim().toUpperCase());
        }
        contract.setStartDate(request.getStartDate());
        contract.setEndDate(request.getEndDate());
        contract.setAutoRenew(request.isAutoRenew());
        contract.setVendor(vendor);

        Contract saved = contractRepository.save(contract);
        auditLogService.recordAction(
                saved,
                "CONTRACT_UPDATED",
                saved.getStatus(),
                saved.getStatus(),
                actor,
                "Updated contract metadata for " + saved.getContractNumber()
        );
        return ContractResponse.from(saved);
    }

    @Transactional
    public void deleteContract(Long id, String actorEmail) {
        Contract contract = findContractById(id);
        assertEditable(contract);
        User actor = findUserByEmail(actorEmail);

        ContractStatus previousStatus = contract.getStatus();
        String contractNumber = contract.getContractNumber();
        String title = contract.getTitle();

        for (ContractVersion version : contract.getVersions()) {
            fileStorageService.deleteIfExists(version.getStoredFileName());
        }
        auditLogService.detachContractFromLogs(id);
        contractRepository.delete(contract);
        auditLogService.recordDeletion(
                id,
                contractNumber,
                previousStatus,
                actor,
                "Deleted contract '" + title + "' (" + contractNumber + ")"
        );
    }

    @Transactional
    public ContractResponse submitContract(Long id, String comments, String actorEmail) {
        Contract contract = findContractById(id);
        User actor = findUserByEmail(actorEmail);
        ContractStatus fromStatus = contract.getStatus();

        transitionStatus(contract, ContractStatus.UNDER_REVIEW);
        contract.setSubmittedAt(LocalDateTime.now());
        if (comments != null && !comments.isBlank()) {
            contract.setReviewComments(comments.trim());
        }

        Contract saved = contractRepository.save(contract);
        auditLogService.recordAction(
                saved,
                "CONTRACT_SUBMITTED",
                fromStatus,
                ContractStatus.UNDER_REVIEW,
                actor,
                hasText(comments) ? comments.trim() : "Submitted contract for legal review"
        );
        return ContractResponse.from(saved);
    }

    @Transactional
    public ContractResponse approveContract(Long id, String comments, String actorEmail) {
        Contract contract = findContractById(id);
        User actor = findUserByEmail(actorEmail);
        ContractStatus fromStatus = contract.getStatus();

        transitionStatus(contract, ContractStatus.APPROVED);
        contract.setReviewedBy(actor);
        contract.setApprovedAt(LocalDateTime.now());
        if (comments != null && !comments.isBlank()) {
            contract.setReviewComments(comments.trim());
        }

        Contract saved = contractRepository.save(contract);
        auditLogService.recordAction(
                saved,
                "CONTRACT_APPROVED",
                fromStatus,
                ContractStatus.APPROVED,
                actor,
                hasText(comments) ? comments.trim() : "Approved contract during legal review"
        );
        return ContractResponse.from(saved);
    }

    @Transactional
    public ContractResponse requestChanges(Long id, String comments, String actorEmail) {
        Contract contract = findContractById(id);
        User actor = findUserByEmail(actorEmail);
        ContractStatus fromStatus = contract.getStatus();

        if (fromStatus != ContractStatus.UNDER_REVIEW) {
            throw new InvalidStateTransitionException(
                    "Changes can only be requested when contract is UNDER_REVIEW (current: " + fromStatus + ")");
        }

        transitionStatus(contract, ContractStatus.DRAFT);
        contract.setReviewedBy(actor);
        String reason = hasText(comments) ? comments.trim() : "Returned to draft for revisions";
        contract.setReviewComments(reason);

        Contract saved = contractRepository.save(contract);
        auditLogService.recordAction(
                saved,
                "CHANGES_REQUESTED",
                fromStatus,
                ContractStatus.DRAFT,
                actor,
                reason
        );
        return ContractResponse.from(saved);
    }

    @Transactional
    public ContractResponse signContract(Long id, String comments, String actorEmail) {
        Contract contract = findContractById(id);
        User actor = findUserByEmail(actorEmail);
        ContractStatus fromStatus = contract.getStatus();

        transitionStatus(contract, ContractStatus.SIGNED);
        contract.setSignedBy(actor);
        contract.setSignedAt(LocalDateTime.now());

        Contract saved = contractRepository.save(contract);
        auditLogService.recordAction(
                saved,
                "CONTRACT_SIGNED",
                fromStatus,
                ContractStatus.SIGNED,
                actor,
                hasText(comments) ? comments.trim() : "Contract executed and signed"
        );
        return ContractResponse.from(saved);
    }

    @Transactional
    public ContractResponse activateContract(Long id, String comments, String actorEmail) {
        Contract contract = findContractById(id);
        User actor = findUserByEmail(actorEmail);
        ContractStatus fromStatus = contract.getStatus();

        transitionStatus(contract, ContractStatus.ACTIVE);
        contract.setActivatedAt(LocalDateTime.now());

        Contract saved = contractRepository.save(contract);
        auditLogService.recordAction(
                saved,
                "CONTRACT_ACTIVATED",
                fromStatus,
                ContractStatus.ACTIVE,
                actor,
                hasText(comments) ? comments.trim() : "Contract activated"
        );
        return ContractResponse.from(saved);
    }

    @Transactional
    public ContractVersionResponse uploadDocument(
            Long contractId,
            MultipartFile file,
            String notes,
            String actorEmail) {
        Contract contract = findContractById(contractId);
        assertEditable(contract);
        User actor = findUserByEmail(actorEmail);

        FileStorageService.StoredFile stored = fileStorageService.storeFile(file, contractId);
        int nextVersion = contractVersionRepository.findMaxVersionNumberByContractId(contractId) + 1;

        ContractVersion version = new ContractVersion();
        version.setContract(contract);
        version.setVersionNumber(nextVersion);
        version.setFileName(stored.originalFileName());
        version.setStoredFileName(stored.storedFileName());
        version.setFilePath(stored.filePath());
        version.setContentType(stored.contentType());
        version.setFileSize(stored.fileSize());
        version.setNotes(notes);
        version.setUploadedBy(actor);

        ContractVersion savedVersion = contractVersionRepository.save(version);
        auditLogService.recordAction(
                contract,
                "DOCUMENT_UPLOADED",
                contract.getStatus(),
                contract.getStatus(),
                actor,
                "Uploaded version v" + nextVersion + ": " + stored.originalFileName()
        );
        return ContractVersionResponse.from(savedVersion);
    }

    @Transactional(readOnly = true)
    public List<ContractVersionResponse> listVersions(Long contractId) {
        if (!contractRepository.existsById(contractId)) {
            throw new ResourceNotFoundException("Contract not found with id: " + contractId);
        }
        return contractVersionRepository.findByContractIdOrderByVersionNumberDesc(contractId)
                .stream()
                .map(ContractVersionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentDownload downloadDocument(Long contractId, Long versionId) {
        ContractVersion version = contractVersionRepository.findByIdAndContractId(versionId, contractId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Contract version " + versionId + " not found for contract " + contractId));
        Resource resource = fileStorageService.loadAsResource(version.getStoredFileName());
        return new DocumentDownload(resource, version.getFileName(), version.getContentType());
    }

    @Transactional(readOnly = true)
    public ContractStatsResponse getStats() {
        ContractStatsResponse stats = new ContractStatsResponse();
        long draft = contractRepository.countByStatus(ContractStatus.DRAFT);
        long underReview = contractRepository.countByStatus(ContractStatus.UNDER_REVIEW);
        long approved = contractRepository.countByStatus(ContractStatus.APPROVED);
        long signed = contractRepository.countByStatus(ContractStatus.SIGNED);
        long active = contractRepository.countByStatus(ContractStatus.ACTIVE);
        long expired = contractRepository.countByStatus(ContractStatus.EXPIRED);

        LocalDate today = LocalDate.now();
        long expiringSoon = contractRepository.countByStatusInAndEndDateBetween(
                Set.of(ContractStatus.ACTIVE, ContractStatus.SIGNED),
                today,
                today.plusDays(30)
        );

        Map<String, Long> byStatus = new LinkedHashMap<>();
        byStatus.put(ContractStatus.DRAFT.name(), draft);
        byStatus.put(ContractStatus.UNDER_REVIEW.name(), underReview);
        byStatus.put(ContractStatus.APPROVED.name(), approved);
        byStatus.put(ContractStatus.SIGNED.name(), signed);
        byStatus.put(ContractStatus.ACTIVE.name(), active);
        byStatus.put(ContractStatus.EXPIRED.name(), expired);

        BigDecimal totalValue = contractRepository.sumTotalValue();
        BigDecimal activeValue = contractRepository.sumValueByStatus(ContractStatus.ACTIVE);

        stats.setTotalContracts(draft + underReview + approved + signed + active + expired);
        stats.setDraftCount(draft);
        stats.setUnderReviewCount(underReview);
        stats.setApprovedCount(approved);
        stats.setSignedCount(signed);
        stats.setActiveCount(active);
        stats.setExpiredCount(expired);
        stats.setExpiringSoonCount(expiringSoon);
        stats.setTotalValue(totalValue != null ? totalValue : BigDecimal.ZERO);
        stats.setActiveValue(activeValue != null ? activeValue : BigDecimal.ZERO);
        stats.setCountsByStatus(byStatus);
        return stats;
    }

    @Transactional
    public int processDailyStatusTransitions() {
        LocalDate today = LocalDate.now();
        int transitionedCount = 0;

        // 1. Activate SIGNED contracts whose startDate has arrived (and not already past endDate)
        List<Contract> readyToActivate = contractRepository
                .findByStatusAndStartDateLessThanEqual(ContractStatus.SIGNED, today);
        for (Contract contract : readyToActivate) {
            if (contract.getEndDate() == null || !contract.getEndDate().isBefore(today)) {
                ContractStatus fromStatus = contract.getStatus();
                transitionStatus(contract, ContractStatus.ACTIVE);
                contract.setActivatedAt(LocalDateTime.now());
                contractRepository.save(contract);
                auditLogService.recordSystemAction(
                        contract,
                        "CONTRACT_ACTIVATED",
                        fromStatus,
                        ContractStatus.ACTIVE,
                        "Automatically activated on start date " + contract.getStartDate()
                );
                transitionedCount++;
            }
        }

        // 2. Expire ACTIVE or SIGNED contracts whose endDate is strictly before today
        List<Contract> toExpire = contractRepository.findByStatusInAndEndDateBefore(
                EnumSet.of(ContractStatus.ACTIVE, ContractStatus.SIGNED), today);
        for (Contract contract : toExpire) {
            ContractStatus fromStatus = contract.getStatus();
            transitionStatus(contract, ContractStatus.EXPIRED);
            contract.setExpiredAt(LocalDateTime.now());
            contractRepository.save(contract);
            auditLogService.recordSystemAction(
                    contract,
                    "CONTRACT_EXPIRED",
                    fromStatus,
                    ContractStatus.EXPIRED,
                    "Automatically expired after end date " + contract.getEndDate()
            );
            transitionedCount++;
        }

        return transitionedCount;
    }

    private void transitionStatus(Contract contract, ContractStatus targetStatus) {
        ContractStatus currentStatus = contract.getStatus();
        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new InvalidStateTransitionException(
                    "Invalid status transition from " + currentStatus + " to " + targetStatus);
        }
        contract.setStatus(targetStatus);
    }

    private void assertEditable(Contract contract) {
        if (contract.getStatus().isLockedForEdits()) {
            throw new InvalidStateTransitionException(
                    "Contract " + contract.getContractNumber() + " is " + contract.getStatus()
                            + " and edits are blocked once a contract reaches SIGNED");
        }
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("End date cannot be before start date");
        }
    }

    private String resolveContractNumber(String requested) {
        if (requested != null && !requested.isBlank()) {
            String trimmed = requested.trim();
            if (contractRepository.existsByContractNumber(trimmed)) {
                throw new BadRequestException("Contract number already exists: " + trimmed);
            }
            return trimmed;
        }
        long seq = contractRepository.count() + 1;
        String candidate;
        do {
            candidate = String.format("CTR-%d-%04d", Year.now().getValue(), seq++);
        } while (contractRepository.existsByContractNumber(candidate));
        return candidate;
    }

    private Contract findContractById(Long id) {
        return contractRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found with id: " + id));
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public record DocumentDownload(Resource resource, String fileName, String contentType) {
    }
}
