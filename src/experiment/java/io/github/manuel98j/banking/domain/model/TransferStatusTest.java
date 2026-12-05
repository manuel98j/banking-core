package io.github.manuel98j.banking.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The transitions of rule R11 and the counting of rule R6 are tested through
 * {@link TransferTest}; this class tests the final states only.
 */
class TransferStatusTest {

    // Added to complete line and branch coverage (step 2 of the method)

    @Test
    void anExecutedTransferIsInAFinalState() {
        assertThat(TransferStatus.EXECUTED.isFinal()).isTrue();
    }

    // Added in the revision (step 4 of the method)

    @Test
    void aCreatedTransferIsNotInAFinalState() {
        assertThat(TransferStatus.CREATED.isFinal()).isFalse();
    }
}
