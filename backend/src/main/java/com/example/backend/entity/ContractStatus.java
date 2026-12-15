package com.example.backend.entity;

public enum ContractStatus {
    DRAFT,
    UNDER_REVIEW,
    APPROVED,
    SIGNED,
    ACTIVE,
    EXPIRED;

    public boolean isLockedForEdits() {
        return this == SIGNED || this == ACTIVE || this == EXPIRED;
    }

    public boolean canTransitionTo(ContractStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case DRAFT -> target == UNDER_REVIEW;
            case UNDER_REVIEW -> target == APPROVED || target == DRAFT;
            case APPROVED -> target == SIGNED;
            case SIGNED -> target == ACTIVE || target == EXPIRED;
            case ACTIVE -> target == EXPIRED;
            case EXPIRED -> false;
        };
    }
}
