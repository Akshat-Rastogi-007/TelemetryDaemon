package com.telemtry.telemetryserver.telemetry.domain.repository;

import com.telemtry.telemetryserver.telemetry.domain.model.TelemetryBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface TelemetryBatchRepository extends JpaRepository<TelemetryBatch, Long> {

    Optional<TelemetryBatch> findFirstByAgentIdAndCollectorIdOrderByTimestampDesc(Long agentId, String collectorId);

    Optional<TelemetryBatch> findFirstByAgentIdOrderByTimestampDesc(Long agentId);

    List<TelemetryBatch> findByAgentIdAndTimestampAfterOrderByTimestampAsc(Long agentId, Instant from);

    /**
     * Collectors that have reported recently. The recency window matters: a
     * collector disabled from the dashboard stops reporting, and its stale
     * history rows must not keep appearing in the "latest" view.
     */
    @Query("""
            SELECT DISTINCT b.collectorId FROM TelemetryBatch b
            WHERE b.agentId = :agentId
              AND b.collectorId IS NOT NULL
              AND b.timestamp >= :since
            """)
    List<String> findRecentCollectorIds(@Param("agentId") Long agentId,
                                        @Param("since") Instant since);

    @Query("""
            SELECT b FROM TelemetryBatch b
            WHERE b.agentId = :agentId
              AND b.collectorId = :collectorId
              AND b.timestamp >= :from
              AND b.timestamp <= :to
            ORDER BY b.timestamp ASC
            """)
    List<TelemetryBatch> findHistory(@Param("agentId") Long agentId,
                                     @Param("collectorId") String collectorId,
                                     @Param("from") Instant from,
                                     @Param("to") Instant to);

    long deleteByTimestampBefore(Instant cutoff);
}
