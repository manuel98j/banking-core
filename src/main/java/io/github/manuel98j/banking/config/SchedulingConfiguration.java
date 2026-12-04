package io.github.manuel98j.banking.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables the scheduled execution of transfers. The schedule is the property
 * {@code banking.execution.cron}; the value {@code -} disables it, as the integration
 * tests do.
 */
@Configuration
@EnableScheduling
class SchedulingConfiguration {
}
