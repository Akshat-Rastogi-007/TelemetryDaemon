package agent.heartbeat.transport;

public interface HeartbeatTransport {

    /**
     * Sends a heartbeat and returns the response body, which carries the agent's
     * desired configuration.
     */
    String sendHeartbeat();

}
