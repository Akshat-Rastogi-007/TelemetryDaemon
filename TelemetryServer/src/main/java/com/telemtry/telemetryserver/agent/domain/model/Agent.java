package com.telemtry.telemetryserver.agent.domain.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class Agent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String publicId;

    private String deviceName;

    @Enumerated(EnumType.STRING)
    private AuthType authType;

    private float version;

    @Enumerated(EnumType.STRING)
    private AgentStatus status;

    private String secureHashToken;

    private String installationId;

    @OneToMany(
            mappedBy = "agent",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<Collector> collectors = new ArrayList<>();

    @Embedded
    private SystemInfo systemInfo;

    private long userId;

    /**
     * How often the agent should heartbeat, in seconds. Part of the remotely
     * managed configuration, so offline detection can be tuned per agent.
     */
    private Integer heartbeatIntervalSeconds;

    /**
     * Bumped on every configuration change. The agent only re-applies a config
     * whose version is newer than the one it already runs.
     */
    private long configVersion;

    @CreationTimestamp
    private LocalDateTime registeredAt;
    private LocalDateTime lastSeenAt;
    private LocalDateTime lastHeartBeat;


    @PrePersist
    public void generateId() {
        if (this.publicId == null) {
            this.publicId = "ag_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        }
    }

}
