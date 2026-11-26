package io.github.manuel98j.banking.domain.model;

import org.junit.jupiter.api.Test;

import static io.github.manuel98j.banking.domain.model.TransferStatus.AUTHORIZED;
import static io.github.manuel98j.banking.domain.model.TransferStatus.CANCELLED;
import static io.github.manuel98j.banking.domain.model.TransferStatus.CREATED;
import static io.github.manuel98j.banking.domain.model.TransferStatus.EXECUTED;
import static io.github.manuel98j.banking.domain.model.TransferStatus.REJECTED;
import static org.assertj.core.api.Assertions.assertThat;

class TransferStatusTest {

    @Test
    void allowedTransitions() {
        assertThat(CREATED.canTransitionTo(AUTHORIZED)).isTrue();
        assertThat(AUTHORIZED.canTransitionTo(EXECUTED)).isTrue();
        assertThat(AUTHORIZED.canTransitionTo(CANCELLED)).isTrue();
    }

    @Test
    void forbiddenTransitions() {
        assertThat(CREATED.canTransitionTo(EXECUTED)).isFalse();
        assertThat(EXECUTED.canTransitionTo(CANCELLED)).isFalse();
    }

    @Test
    void finalStates() {
        assertThat(EXECUTED.isFinal()).isTrue();
        assertThat(REJECTED.isFinal()).isTrue();
        assertThat(CREATED.isFinal()).isFalse();
    }
}
