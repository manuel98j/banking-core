package io.github.manuel98j.banking.config;

import io.github.manuel98j.banking.adapter.out.persistence.AccountJpaRepository;
import io.github.manuel98j.banking.adapter.out.persistence.JpaAccountRepository;
import io.github.manuel98j.banking.adapter.out.persistence.JpaTransferRepository;
import io.github.manuel98j.banking.adapter.out.persistence.TransferJpaRepository;
import io.github.manuel98j.banking.application.port.in.AccountBlockingUseCase;
import io.github.manuel98j.banking.application.port.in.CancelTransferUseCase;
import io.github.manuel98j.banking.application.port.in.ExecuteDueTransfersUseCase;
import io.github.manuel98j.banking.application.port.in.ExecuteTransferUseCase;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.application.service.AccountBlockingService;
import io.github.manuel98j.banking.application.service.CancelTransferService;
import io.github.manuel98j.banking.application.service.ExecuteDueTransfersService;
import io.github.manuel98j.banking.application.service.ExecuteTransferService;
import io.github.manuel98j.banking.application.service.SubmitTransferService;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.rules.BusinessCalendar;
import io.github.manuel98j.banking.domain.rules.FeeCalculator;
import io.github.manuel98j.banking.domain.rules.LimitPolicy;
import io.github.manuel98j.banking.domain.rules.TransferSettlement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Wires domain, application services and adapters together. Domain classes
 * know nothing about Spring: every configurable parameter comes from here.
 */
@Configuration
public class DomainConfiguration {

    private static final String ADDITIONAL_CLOSING_DAYS = "banking.additional-closing-days";

    @Bean
    Clock clock(@Value("${banking.time-zone}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }

    @Bean
    LimitPolicy limitPolicy(@Value("${banking.limits.per-transaction}") String perTransaction,
                            @Value("${banking.limits.daily}") String daily) {
        return new LimitPolicy(Money.euro(perTransaction), Money.euro(daily));
    }

    @Bean
    FeeCalculator feeCalculator(
            @Value("${banking.fees.sepa}") String sepa,
            @Value("${banking.fees.non-sepa.rate}") String rate,
            @Value("${banking.fees.non-sepa.minimum}") String minimum,
            @Value("${banking.fees.non-sepa.maximum}") String maximum) {
        return new FeeCalculator(Money.euro(sepa), new BigDecimal(rate),
                Money.euro(minimum), Money.euro(maximum));
    }

    @Bean
    BusinessCalendar businessCalendar(@Value("${banking.cut-off-time}") String cutOffTime, Environment environment) {
        return new BusinessCalendar(LocalTime.parse(cutOffTime), additionalClosingDays(environment));
    }

    /**
     * Closing days added to the TARGET ones with {@code banking.additional-closing-days}: ISO
     * dates, as a YAML list or separated by commas. An invalid date stops the startup.
     */
    private static Set<LocalDate> additionalClosingDays(Environment environment) {
        List<String> values = Binder.get(environment)
                .bind(ADDITIONAL_CLOSING_DAYS, Bindable.listOf(String.class))
                .orElse(List.of());
        Set<LocalDate> days = new HashSet<>();
        for (String value : values) {
            if (!value.isBlank()) {
                days.add(parseDay(value.strip()));
            }
        }
        return days;
    }

    private static LocalDate parseDay(String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date in " + ADDITIONAL_CLOSING_DAYS + ": " + value, e);
        }
    }

    @Bean
    AccountRepository accountRepository(AccountJpaRepository rows) {
        return new JpaAccountRepository(rows);
    }

    @Bean
    TransferRepository transferRepository(TransferJpaRepository rows) {
        return new JpaTransferRepository(rows);
    }

    @Bean
    TransferSettlement transferSettlement() {
        return new TransferSettlement();
    }

    @Bean
    SubmitTransferUseCase submitTransfer(AccountRepository accounts, TransferRepository transfers,
                                         LimitPolicy limits, FeeCalculator fees, BusinessCalendar calendar,
                                         Clock clock, PlatformTransactionManager transactionManager) {
        SubmitTransferService service = new SubmitTransferService(accounts, transfers, limits, fees, calendar, clock);
        return new TransactionalSubmitTransferUseCase(service, new TransactionTemplate(transactionManager));
    }

    @Bean
    CancelTransferUseCase cancelTransfer(AccountRepository accounts, TransferRepository transfers,
                                         TransferSettlement settlement,
                                         PlatformTransactionManager transactionManager) {
        CancelTransferService service = new CancelTransferService(accounts, transfers, settlement);
        return new TransactionalCancelTransferUseCase(service, new TransactionTemplate(transactionManager));
    }

    @Bean
    ExecuteTransferUseCase executeTransfer(AccountRepository accounts, TransferRepository transfers,
                                           TransferSettlement settlement,
                                           PlatformTransactionManager transactionManager) {
        ExecuteTransferService service = new ExecuteTransferService(accounts, transfers, settlement);
        return new TransactionalExecuteTransferUseCase(service, new TransactionTemplate(transactionManager));
    }

    /** No transaction around the whole run: every transfer is executed in a transaction of its own. */
    @Bean
    ExecuteDueTransfersUseCase executeDueTransfers(TransferRepository transfers, ExecuteTransferUseCase executeTransfer,
                                                   BusinessCalendar calendar, Clock clock) {
        return new ExecuteDueTransfersService(transfers, executeTransfer, calendar, clock);
    }

    @Bean
    AccountBlockingUseCase accountBlocking(AccountRepository accounts) {
        return new AccountBlockingService(accounts);
    }
}
