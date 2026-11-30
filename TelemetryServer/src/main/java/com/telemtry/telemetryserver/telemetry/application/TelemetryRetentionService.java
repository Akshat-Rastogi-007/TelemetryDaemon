package com.telemtry.telemetryserver.telemetry.application;

import com.telemtry.telemetryserver.telemetry.domain.repository.TelemetryBatchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Deletes telemetry older than the configured retention window so the database
 * does not grow without bound.
 */
@Service
public class TelemetryRetentionService {

    private static final Logger logger = LoggerFactory.getLogger(TelemetryRetentionService.class);

    private final TelemetryBatchRepository telemetryBatchRepository;

    @Value("${telemetry.retention.days:14}")
    private long retentionDays;

    public TelemetryRetentionService(TelemetryBatchRepository telemetryBatchRepository) {
        this.telemetryBatchRepository = telemetryBatchRepository;
    }

    @Scheduled(cron = "${telemetry.retention.cron:0 0 3 * * *}")
    @Transactional
    public void purgeExpiredTelemetry() {

        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);

        long deleted = telemetryBatchRepository.deleteByTimestampBefore(cutoff);

        logger.info("Telemetry retention: deleted {} batch(es) older than {} days.", deleted, retentionDays);
    }
}
