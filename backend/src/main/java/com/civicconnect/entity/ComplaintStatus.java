package com.civicconnect.entity;

import java.util.List;

public enum ComplaintStatus {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    REJECTED("Rejected");

    private final String label;

    ComplaintStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public List<ComplaintStatus> allowedTransitions() {
        return switch (this) {
            case SUBMITTED -> List.of(UNDER_REVIEW, IN_PROGRESS, REJECTED);
            case UNDER_REVIEW -> List.of(IN_PROGRESS, RESOLVED, REJECTED);
            case IN_PROGRESS -> List.of(RESOLVED, REJECTED);
            case RESOLVED, REJECTED -> List.of();
        };
    }

    public boolean canTransitionTo(ComplaintStatus target) {
        return target != null && allowedTransitions().contains(target);
    }

    public boolean isTerminal() {
        return this == RESOLVED || this == REJECTED;
    }
}
