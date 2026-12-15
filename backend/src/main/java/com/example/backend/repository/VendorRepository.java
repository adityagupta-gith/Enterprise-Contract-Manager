package com.example.backend.repository;

import com.example.backend.entity.Vendor;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VendorRepository extends JpaRepository<Vendor, Long> {

    Optional<Vendor> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
