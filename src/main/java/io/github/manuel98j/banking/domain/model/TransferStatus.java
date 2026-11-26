package io.github.manuel98j.banking.domain.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Life cycle of a transfer.
 *
 * <pre>
 * CREATED ──► AUTHORIZED ──► EXECUTED
 *    │               │
 *    ├──► REJECTED  ◄┤
 *    └──► CANCELLED ◄┘
 * </pre>
 *
 * EXECUTED, REJECTED and CANCELLED are final states.
 */
public enum TransferStatus {

    CREATED,
    AUTHORIZED,
    EXECUTED,
    REJECTED,
    CANCELLED;

    private static final Map<TransferStatus, Set<TransferStatus>> TRANSITIONS = Map.of(
            CREATED, EnumSet.of(AUTHORIZED, REJECTED, CANCELLED),
            AUTHORIZED, EnumSet.of(EXECUTED, REJECTED, CANCELLED),
            EXECUTED, EnumSet.noneOf(TransferStatus.class),
            REJECTED, EnumSet.noneOf(TransferStatus.class),
            CANCELLED, EnumSet.noneOf(TransferStatus.class));

    public boolean canTransitionTo(TransferStatus next) {
        return TRANSITIONS.get(this).contains(next);
    }

    public boolean isFinal() {
        return TRANSITIONS.get(this).isEmpty();
    }

    /**
     * A rejected or cancelled transfer does not count towards the daily limit;
     * every other transfer does, whether or not it has been executed yet.
     */
    public boolean countsTowardsDailyLimit() {
        return this != REJECTED && this != CANCELLED;
    }
}
