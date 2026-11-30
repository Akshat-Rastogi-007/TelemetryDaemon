package configuration;

import java.time.Duration;


public class AgentConfig {

    private String agentId;
    private String serverUrl;
    private Duration heartbeatDuration;
    private Duration metricDuration;
    private String transportType;
    private float version;


    public Duration getMetricDuration() {
        return metricDuration;
    }

    public void setMetricDuration(Duration metricDuration) {
        this.metricDuration = metricDuration;
    }

    public float getVersion() {
        return version;
    }

    public void setVersion(float version) {
        this.version = version;
    }

    public String getTransportType() {
        return transportType;
    }

    public void setTransportType(String transportType) {
        this.transportType = transportType;
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public void setServerUrl(String serverUrl) {
        this.serverUrl = serverUrl;
    }


    public Duration getHeartbeatDuration() {
        return heartbeatDuration;
    }

    public void setHeartbeatDuration(Duration heartbeatDuration) {
        this.heartbeatDuration = heartbeatDuration;
    }

    @Override
    public String toString() {
        return "AgentConfig{" +
                "serverUrl='" + serverUrl + '\'' +
                ", heartbeatDuration=" + heartbeatDuration +
                ", metricDuration=" + metricDuration +
                ", transportType='" + transportType + '\'' +
                ", version=" + version +
                '}';
    }
}
