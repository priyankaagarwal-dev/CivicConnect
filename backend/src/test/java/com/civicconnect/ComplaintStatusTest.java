package com.civicconnect;

import static org.assertj.core.api.Assertions.assertThat;

import com.civicconnect.entity.ComplaintStatus;
import org.junit.jupiter.api.Test;

class ComplaintStatusTest {

    @Test
    void submittedAllowsReviewInProgressOrRejected() {
        assertThat(ComplaintStatus.SUBMITTED.canTransitionTo(ComplaintStatus.UNDER_REVIEW)).isTrue();
        assertThat(ComplaintStatus.SUBMITTED.canTransitionTo(ComplaintStatus.IN_PROGRESS)).isTrue();
        assertThat(ComplaintStatus.SUBMITTED.canTransitionTo(ComplaintStatus.REJECTED)).isTrue();
        assertThat(ComplaintStatus.SUBMITTED.canTransitionTo(ComplaintStatus.RESOLVED)).isFalse();
        assertThat(ComplaintStatus.SUBMITTED.canTransitionTo(ComplaintStatus.SUBMITTED)).isFalse();
    }

    @Test
    void underReviewAllowsInProgressResolvedOrRejected() {
        assertThat(ComplaintStatus.UNDER_REVIEW.canTransitionTo(ComplaintStatus.IN_PROGRESS)).isTrue();
        assertThat(ComplaintStatus.UNDER_REVIEW.canTransitionTo(ComplaintStatus.RESOLVED)).isTrue();
        assertThat(ComplaintStatus.UNDER_REVIEW.canTransitionTo(ComplaintStatus.REJECTED)).isTrue();
        assertThat(ComplaintStatus.UNDER_REVIEW.canTransitionTo(ComplaintStatus.SUBMITTED)).isFalse();
    }

    @Test
    void terminalStatusesDisallowFurtherTransitions() {
        for (ComplaintStatus target : ComplaintStatus.values()) {
            assertThat(ComplaintStatus.RESOLVED.canTransitionTo(target)).isFalse();
            assertThat(ComplaintStatus.REJECTED.canTransitionTo(target)).isFalse();
        }
        assertThat(ComplaintStatus.RESOLVED.isTerminal()).isTrue();
        assertThat(ComplaintStatus.REJECTED.isTerminal()).isTrue();
        assertThat(ComplaintStatus.IN_PROGRESS.isTerminal()).isFalse();
    }
}
