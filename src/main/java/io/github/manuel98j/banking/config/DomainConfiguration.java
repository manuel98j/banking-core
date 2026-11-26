package io.github.manuel98j.banking.config;

import io.github.manuel98j.banking.adapter.out.persistence.AccountJpaRepository;
import io.github.manuel98j.banking.adapter.out.persistence.JpaAccountRepository;
import io.github.manuel98j.banking.adapter.out.persistence.JpaTransferRepository;
import io.github.manuel98j.banking.adapter.out.persistence.TransferJpaRepository;
import io.github.manuel98j.banking.application.port.in.SubmitTransferUseCase;
import io.github.manuel98j.banking.application.port.out.AccountRepository;
import io.github.manuel98j.banking.application.port.out.TransferRepository;
import io.github.manuel98j.banking.application.service.SubmitTransferService;
import io.github.manuel98j.banking.domain.model.Money;
import io.github.manuel98j.banking.domain.rules.BusinessCalendar;
import io.github.manuel98j.banking.domain.rules.FeeCalculator;
import io.github.manuel98j.banking.domain.rules.LimitPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;

/**
 * Wires domain, application services and adapters together. Domain classes
 * know nothing about Spring: every configurable parameter comes from here.
 */
@Configuration
public class DomainConfiguration {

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
    BusinessCalendar businessCalendar(@Value("${banking.cut-off-time}") String cutOffTime) {
        return new BusinessCalendar(LocalTime.parse(cutOffTime), Set.of());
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
    SubmitTransferUseCase submitTransfer(AccountRepository accounts, TransferRepository transfers,
                                         LimitPolicy limits, FeeCalculator fees, BusinessCalendar calendar,
                                         Clock clock, PlatformTransactionManager transactionManager) {
        SubmitTransferService service = new SubmitTransferService(accounts, transfers, limits, fees, calendar, clock);
        return new TransactionalSubmitTransferUseCase(service, new TransactionTemplate(transactionManager));
    }
}
