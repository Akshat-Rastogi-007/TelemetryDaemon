package agent.config;

/**
 * Applied when the server's desired config changes. Kept as an interface so the
 * heartbeat does not need to know how the scheduler works.
 */
public interface AgentConfigApplier {

    void apply(RemoteAgentConfig config);
}
