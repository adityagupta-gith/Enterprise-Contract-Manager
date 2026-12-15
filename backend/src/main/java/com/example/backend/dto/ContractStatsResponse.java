package com.example.backend.dto;

import java.math.BigDecimal;
import java.util.Map;

public class ContractStatsResponse {

    private long totalContracts;
    private long draftCount;
    private long underReviewCount;
    private long approvedCount;
    private long signedCount;
    private long activeCount;
    private long expiredCount;
    private long expiringSoonCount;
    private BigDecimal totalValue;
    private BigDecimal activeValue;
    private Map<String, Long> countsByStatus;

    public long getTotalContracts() {
        return totalContracts;
    }

    public void setTotalContracts(long totalContracts) {
        this.totalContracts = totalContracts;
    }

    public long getDraftCount() {
        return draftCount;
    }

    public void setDraftCount(long draftCount) {
        this.draftCount = draftCount;
    }

    public long getUnderReviewCount() {
        return underReviewCount;
    }

    public void setUnderReviewCount(long underReviewCount) {
        this.underReviewCount = underReviewCount;
    }

    public long getApprovedCount() {
        return approvedCount;
    }

    public void setApprovedCount(long approvedCount) {
        this.approvedCount = approvedCount;
    }

    public long getSignedCount() {
        return signedCount;
    }

    public void setSignedCount(long signedCount) {
        this.signedCount = signedCount;
    }

    public long getActiveCount() {
        return activeCount;
    }

    public void setActiveCount(long activeCount) {
        this.activeCount = activeCount;
    }

    public long getExpiredCount() {
        return expiredCount;
    }

    public void setExpiredCount(long expiredCount) {
        this.expiredCount = expiredCount;
    }

    public long getExpiringSoonCount() {
        return expiringSoonCount;
    }

    public void setExpiringSoonCount(long expiringSoonCount) {
        this.expiringSoonCount = expiringSoonCount;
    }

    public BigDecimal getTotalValue() {
        return totalValue;
    }

    public void setTotalValue(BigDecimal totalValue) {
        this.totalValue = totalValue;
    }

    public BigDecimal getActiveValue() {
        return activeValue;
    }

    public void setActiveValue(BigDecimal activeValue) {
        this.activeValue = activeValue;
    }

    public Map<String, Long> getCountsByStatus() {
        return countsByStatus;
    }

    public void setCountsByStatus(Map<String, Long> countsByStatus) {
        this.countsByStatus = countsByStatus;
    }
}
