package com.example.backend.repository;

import com.example.backend.entity.ContractVersion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContractVersionRepository extends JpaRepository<ContractVersion, Long> {

    List<ContractVersion> findByContractIdOrderByVersionNumberDesc(Long contractId);

    Optional<ContractVersion> findByIdAndContractId(Long id, Long contractId);

    @Query("SELECT COALESCE(MAX(cv.versionNumber), 0) FROM ContractVersion cv WHERE cv.contract.id = :contractId")
    Integer findMaxVersionNumberByContractId(@Param("contractId") Long contractId);
}
