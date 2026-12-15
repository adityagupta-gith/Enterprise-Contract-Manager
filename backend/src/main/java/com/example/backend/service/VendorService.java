package com.example.backend.service;

import com.example.backend.dto.VendorRequest;
import com.example.backend.dto.VendorResponse;
import com.example.backend.entity.Vendor;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.repository.VendorRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VendorService {

    private final VendorRepository vendorRepository;

    public VendorService(VendorRepository vendorRepository) {
        this.vendorRepository = vendorRepository;
    }

    @Transactional(readOnly = true)
    public List<VendorResponse> listVendors() {
        return vendorRepository.findAll().stream()
                .map(VendorResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VendorResponse getVendor(Long id) {
        Vendor vendor = vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor not found with id: " + id));
        return VendorResponse.from(vendor);
    }

    @Transactional
    public VendorResponse createVendor(VendorRequest request) {
        if (vendorRepository.existsByNameIgnoreCase(request.getName().trim())) {
            throw new BadRequestException("Vendor already exists with name: " + request.getName());
        }
        Vendor vendor = new Vendor();
        applyRequest(vendor, request);
        return VendorResponse.from(vendorRepository.save(vendor));
    }

    @Transactional
    public VendorResponse updateVendor(Long id, VendorRequest request) {
        Vendor vendor = vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor not found with id: " + id));
        vendorRepository.findByNameIgnoreCase(request.getName().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BadRequestException("Another vendor already exists with name: " + request.getName());
                });
        applyRequest(vendor, request);
        return VendorResponse.from(vendorRepository.save(vendor));
    }

    @Transactional
    public void deleteVendor(Long id) {
        if (!vendorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Vendor not found with id: " + id);
        }
        vendorRepository.deleteById(id);
    }

    private void applyRequest(Vendor vendor, VendorRequest request) {
        vendor.setName(request.getName().trim());
        vendor.setContactName(request.getContactName());
        vendor.setContactEmail(request.getContactEmail().trim());
        vendor.setPhone(request.getPhone());
        vendor.setAddress(request.getAddress());
        vendor.setTaxId(request.getTaxId());
    }
}
