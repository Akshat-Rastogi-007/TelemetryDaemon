package com.telemtry.telemetryserver.telemetry.domain.model;


import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "telemetry_batch", indexes = {
        @Index(name = "idx_batch_agent_timestamp", columnList = "agent_id, timestamp")
})
@Data
public class TelemetryBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private Instant timestamp;

    @Column(name = "agent_id", nullable = false)
    private Long agentId;

    @Column(name = "collector_id")
    private String collectorId;

    @OneToMany(
            mappedBy = "telemetryBatch",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<Metric> metrics = new ArrayList<>();


}
