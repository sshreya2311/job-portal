package com.jobportal.entity;

public enum ApplicationStatus {
    APPLIED,
    SHORTLISTED,
    REJECTED;

    /**
     * The allowed workflow (a tiny state machine):
     * APPLIED -> SHORTLISTED or REJECTED, SHORTLISTED -> REJECTED, REJECTED is final.
     */
    public boolean canTransitionTo(ApplicationStatus next) {
        return switch (this) {
            case APPLIED -> next == SHORTLISTED || next == REJECTED;
            case SHORTLISTED -> next == REJECTED;
            case REJECTED -> false;
        };
    }
}
