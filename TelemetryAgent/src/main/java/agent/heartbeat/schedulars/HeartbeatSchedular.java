package agent.heartbeat.schedulars;

import java.time.Duration;

public interface HeartbeatSchedular {

    void schedule(Runnable task, Duration interval);

    /**
     * Replaces the running heartbeat interval. The next tick happens after the
     * new interval, so the agent's cadence follows remote configuration.
     */
    void reschedule(Duration interval);

    void stop();
}
