package com.example.backend.repository;

import com.example.backend.entity.Contract;
import com.example.backend.entity.ContractStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContractRepository extends JpaRepository<Contract, Long> {

    boolean existsByContractNumber(String contractNumber);

    List<Contract> findAllByOrderByUpdatedAtDesc();

    List<Contract> findByStatusOrderByUpdatedAtDesc(ContractStatus status);

    @Query("""
            SELECT c FROM Contract c
            JOIN FETCH c.vendor v
            JOIN FETCH c.createdBy cb
            WHERE (:status IS NULL OR c.status = :status)
              AND (:vendorId IS NULL OR v.id = :vendorId)
              AND (:search IS NULL
                   OR LOWER(c.title) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%'))
                   OR LOWER(c.contractNumber) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%'))
                   OR LOWER(v.name) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%')))
            ORDER BY c.updatedAt DESC
            """)
    List<Contract> searchContracts(
            @Param("status") ContractStatus status,
            @Param("vendorId") Long vendorId,
            @Param("search") String search);

    long countByStatus(ContractStatus status);

    long countByStatusInAndEndDateBetween(Collection<ContractStatus> statuses, LocalDate start, LocalDate end);

    List<Contract> findByStatusAndStartDateLessThanEqual(ContractStatus status, LocalDate date);

    List<Contract> findByStatusInAndEndDateBefore(Collection<ContractStatus> statuses, LocalDate date);

    @Query("SELECT COALESCE(SUM(c.contractValue), 0) FROM Contract c")
    BigDecimal sumTotalValue();

    @Query("SELECT COALESCE(SUM(c.contractValue), 0) FROM Contract c WHERE c.status = :status")
    BigDecimal sumValueByStatus(@Param("status") ContractStatus status);
}
