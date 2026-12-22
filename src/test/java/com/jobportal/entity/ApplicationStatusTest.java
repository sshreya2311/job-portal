package com.jobportal.entity;

import org.junit.jupiter.api.Test;

import static com.jobportal.entity.ApplicationStatus.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationStatusTest {

    @Test
    void appliedCanMoveToShortlistedOrRejected() {
        assertTrue(APPLIED.canTransitionTo(SHORTLISTED));
        assertTrue(APPLIED.canTransitionTo(REJECTED));
    }

    @Test
    void shortlistedCanOnlyBeRejected() {
        assertTrue(SHORTLISTED.canTransitionTo(REJECTED));
        assertFalse(SHORTLISTED.canTransitionTo(APPLIED));
    }

    @Test
    void rejectedIsFinal() {
        assertFalse(REJECTED.canTransitionTo(APPLIED));
        assertFalse(REJECTED.canTransitionTo(SHORTLISTED));
        assertFalse(REJECTED.canTransitionTo(REJECTED));
    }

    @Test
    void staysInSameStatusIsNotATransition() {
        assertFalse(APPLIED.canTransitionTo(APPLIED));
    }
}
