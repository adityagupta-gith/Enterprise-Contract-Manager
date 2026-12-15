package com.example.backend.service;

import com.example.backend.entity.Contract;
import com.example.backend.entity.ContractStatus;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.Vendor;
import com.example.backend.repository.ContractRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.repository.VendorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final VendorRepository vendorRepository;
    private final ContractRepository contractRepository;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            VendorRepository vendorRepository,
            ContractRepository contractRepository,
            AuditLogService auditLogService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.vendorRepository = vendorRepository;
        this.contractRepository = contractRepository;
        this.auditLogService = auditLogService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        User creator = seedUser("creator@demo.com", "Alex Morgan", Role.CREATOR);
        User reviewer = seedUser("reviewer@demo.com", "Jordan Vance", Role.LEGAL_REVIEWER);
        User signatory = seedUser("signatory@demo.com", "Elena Rostova", Role.SIGNATORY);

        if (vendorRepository.count() > 0 || contractRepository.count() > 0) {
            return;
        }

        Vendor apex = vendorRepository.save(new Vendor(
                "Apex Cloud Systems",
                "Marcus Chen",
                "legal@apexcloud.example.com",
                "+1-415-555-0142",
                "500 Howard St, San Francisco, CA 94105",
                "US-94-3829104"
        ));
        Vendor northstar = vendorRepository.save(new Vendor(
                "Northstar Legal Partners",
                "Claire Bennett",
                "billing@northstarlegal.example.com",
                "+1-212-555-0188",
                "200 Park Ave, New York, NY 10166",
                "US-13-7741290"
        ));
        Vendor meridian = vendorRepository.save(new Vendor(
                "Meridian Logistics Group",
                "David Kowalski",
                "contracts@meridianlogistics.example.com",
                "+1-312-555-0165",
                "233 S Wacker Dr, Chicago, IL 60606",
                "US-36-5501928"
        ));
        Vendor helios = vendorRepository.save(new Vendor(
                "Helios Data Analytics",
                "Priya Nair",
                "compliance@heliosdata.example.com",
                "+1-206-555-0194",
                "400 Broad St, Seattle, WA 98109",
                "US-91-6620143"
        ));

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        // 1. DRAFT
        Contract c1 = createBaseContract(
                "CTR-2026-0001",
                "Enterprise Cloud Infrastructure MSA",
                "Master Services Agreement covering dedicated Kubernetes clusters, disaster recovery, and 99.99% uptime SLA.",
                "MSA",
                ContractStatus.DRAFT,
                new BigDecimal("185000.00"),
                today.plusDays(30),
                today.plusYears(2),
                true,
                apex,
                creator
        );
        c1 = contractRepository.save(c1);
        auditLogService.recordAction(c1, "CONTRACT_CREATED", null, ContractStatus.DRAFT, creator,
                "Drafted Master Services Agreement for Apex Cloud Systems");

        // 2. UNDER_REVIEW
        Contract c2 = createBaseContract(
                "CTR-2026-0002",
                "Global Data Processing Addendum & NDA",
                "Mutual non-disclosure and GDPR/CCPA data processing terms for telemetry analytics integration.",
                "NDA",
                ContractStatus.UNDER_REVIEW,
                new BigDecimal("45000.00"),
                today.plusDays(15),
                today.plusYears(1),
                false,
                helios,
                creator
        );
        c2.setSubmittedAt(now.minusDays(2));
        c2 = contractRepository.save(c2);
        auditLogService.recordAction(c2, "CONTRACT_CREATED", null, ContractStatus.DRAFT, creator,
                "Created NDA and DPA draft");
        auditLogService.recordAction(c2, "CONTRACT_SUBMITTED", ContractStatus.DRAFT, ContractStatus.UNDER_REVIEW, creator,
                "Submitted to legal team for GDPR clause review");

        // 3. APPROVED
        Contract c3 = createBaseContract(
                "CTR-2026-0003",
                "North America Supply Chain Logistics SLA",
                "Service Level Agreement for regional cold-chain warehousing and 48-hour fulfillment guarantees.",
                "SLA",
                ContractStatus.APPROVED,
                new BigDecimal("320000.00"),
                today.plusDays(10),
                today.plusYears(3),
                true,
                meridian,
                creator
        );
        c3.setSubmittedAt(now.minusDays(5));
        c3.setReviewedBy(reviewer);
        c3.setApprovedAt(now.minusDays(1));
        c3.setReviewComments("Indemnity cap and SLA penalty schedules verified and approved.");
        c3 = contractRepository.save(c3);
        auditLogService.recordAction(c3, "CONTRACT_CREATED", null, ContractStatus.DRAFT, creator,
                "Created Logistics SLA");
        auditLogService.recordAction(c3, "CONTRACT_SUBMITTED", ContractStatus.DRAFT, ContractStatus.UNDER_REVIEW, creator,
                "Submitted for legal review");
        auditLogService.recordAction(c3, "CONTRACT_APPROVED", ContractStatus.UNDER_REVIEW, ContractStatus.APPROVED, reviewer,
                "Indemnity cap and SLA penalty schedules verified and approved.");

        // 4. SIGNED
        Contract c4 = createBaseContract(
                "CTR-2026-0004",
                "Annual Outside Counsel Retainer Agreement",
                "Retainer for intellectual property, commercial contracting, and regulatory advisory services.",
                "RETAINER",
                ContractStatus.SIGNED,
                new BigDecimal("120000.00"),
                today.plusDays(5),
                today.plusYears(1),
                false,
                northstar,
                creator
        );
        c4.setSubmittedAt(now.minusDays(9));
        c4.setReviewedBy(reviewer);
        c4.setApprovedAt(now.minusDays(6));
        c4.setSignedBy(signatory);
        c4.setSignedAt(now.minusDays(2));
        c4.setReviewComments("Standard outside counsel terms approved.");
        c4 = contractRepository.save(c4);
        auditLogService.recordAction(c4, "CONTRACT_CREATED", null, ContractStatus.DRAFT, creator,
                "Created outside counsel retainer");
        auditLogService.recordAction(c4, "CONTRACT_SUBMITTED", ContractStatus.DRAFT, ContractStatus.UNDER_REVIEW, creator,
                "Submitted for legal review");
        auditLogService.recordAction(c4, "CONTRACT_APPROVED", ContractStatus.UNDER_REVIEW, ContractStatus.APPROVED, reviewer,
                "Standard outside counsel terms approved.");
        auditLogService.recordAction(c4, "CONTRACT_SIGNED", ContractStatus.APPROVED, ContractStatus.SIGNED, signatory,
                "Signed by authorized signatory; awaiting effective start date");

        // 5. ACTIVE (ending in 21 days so dashboard highlights expiring soon)
        Contract c5 = createBaseContract(
                "CTR-2026-0005",
                "Managed Kubernetes Support SOW",
                "Statement of Work for 24/7 SRE support, security patching, and quarterly architecture reviews.",
                "SOW",
                ContractStatus.ACTIVE,
                new BigDecimal("240000.00"),
                today.minusMonths(11),
                today.plusDays(21),
                true,
                apex,
                creator
        );
        c5.setSubmittedAt(now.minusMonths(11).minusDays(10));
        c5.setReviewedBy(reviewer);
        c5.setApprovedAt(now.minusMonths(11).minusDays(7));
        c5.setSignedBy(signatory);
        c5.setSignedAt(now.minusMonths(11).minusDays(3));
        c5.setActivatedAt(now.minusMonths(11));
        c5.setReviewComments("Approved SOW milestones and support tiers.");
        c5 = contractRepository.save(c5);
        auditLogService.recordAction(c5, "CONTRACT_CREATED", null, ContractStatus.DRAFT, creator,
                "Created Kubernetes Support SOW");
        auditLogService.recordAction(c5, "CONTRACT_SUBMITTED", ContractStatus.DRAFT, ContractStatus.UNDER_REVIEW, creator,
                "Submitted for legal review");
        auditLogService.recordAction(c5, "CONTRACT_APPROVED", ContractStatus.UNDER_REVIEW, ContractStatus.APPROVED, reviewer,
                "Approved SOW milestones and support tiers.");
        auditLogService.recordAction(c5, "CONTRACT_SIGNED", ContractStatus.APPROVED, ContractStatus.SIGNED, signatory,
                "Executed SOW");
        auditLogService.recordSystemAction(c5, "CONTRACT_ACTIVATED", ContractStatus.SIGNED, ContractStatus.ACTIVE,
                "Activated on contract start date");

        // 6. EXPIRED
        Contract c6 = createBaseContract(
                "CTR-2025-0006",
                "Legacy BI Analytics Platform License",
                "Annual enterprise seat license for legacy reporting dashboards and scheduled exports.",
                "LICENSE",
                ContractStatus.EXPIRED,
                new BigDecimal("95000.00"),
                today.minusYears(1).minusMonths(1),
                today.minusDays(14),
                false,
                helios,
                creator
        );
        c6.setSubmittedAt(now.minusYears(1).minusMonths(1).minusDays(12));
        c6.setReviewedBy(reviewer);
        c6.setApprovedAt(now.minusYears(1).minusMonths(1).minusDays(8));
        c6.setSignedBy(signatory);
        c6.setSignedAt(now.minusYears(1).minusMonths(1).minusDays(4));
        c6.setActivatedAt(now.minusYears(1).minusMonths(1));
        c6.setExpiredAt(now.minusDays(14));
        c6.setReviewComments("License terms cleared.");
        c6 = contractRepository.save(c6);
        auditLogService.recordAction(c6, "CONTRACT_CREATED", null, ContractStatus.DRAFT, creator,
                "Created legacy BI license agreement");
        auditLogService.recordAction(c6, "CONTRACT_SUBMITTED", ContractStatus.DRAFT, ContractStatus.UNDER_REVIEW, creator,
                "Submitted for review");
        auditLogService.recordAction(c6, "CONTRACT_APPROVED", ContractStatus.UNDER_REVIEW, ContractStatus.APPROVED, reviewer,
                "License terms cleared.");
        auditLogService.recordAction(c6, "CONTRACT_SIGNED", ContractStatus.APPROVED, ContractStatus.SIGNED, signatory,
                "Executed license agreement");
        auditLogService.recordSystemAction(c6, "CONTRACT_ACTIVATED", ContractStatus.SIGNED, ContractStatus.ACTIVE,
                "Activated on start date");
        auditLogService.recordSystemAction(c6, "CONTRACT_EXPIRED", ContractStatus.ACTIVE, ContractStatus.EXPIRED,
                "Automatically expired after end date");
    }

    private User seedUser(String email, String fullName, Role role) {
        return userRepository.findByEmail(email)
                .orElseGet(() -> userRepository.save(new User(
                        email,
                        passwordEncoder.encode("password123"),
                        fullName,
                        role
                )));
    }

    private Contract createBaseContract(
            String contractNumber,
            String title,
            String description,
            String contractType,
            ContractStatus status,
            BigDecimal value,
            LocalDate startDate,
            LocalDate endDate,
            boolean autoRenew,
            Vendor vendor,
            User creator) {
        Contract contract = new Contract();
        contract.setContractNumber(contractNumber);
        contract.setTitle(title);
        contract.setDescription(description);
        contract.setContractType(contractType);
        contract.setStatus(status);
        contract.setContractValue(value);
        contract.setCurrency("USD");
        contract.setStartDate(startDate);
        contract.setEndDate(endDate);
        contract.setAutoRenew(autoRenew);
        contract.setVendor(vendor);
        contract.setCreatedBy(creator);
        return contract;
    }
}
