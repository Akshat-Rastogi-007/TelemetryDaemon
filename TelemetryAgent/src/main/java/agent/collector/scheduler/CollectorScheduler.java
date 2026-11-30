package agent.collector.scheduler;

import agent.collector.CollectorRegister;
import agent.collector.manager.CollectorManager;
import agent.config.AgentConfigApplier;
import agent.config.RemoteAgentConfig;
import agent.reporter.Reporter;
import agent.schedular.Scheduler;
import configuration.AgentConfig;

import java.time.Duration;
import java.util.List;

public class CollectorScheduler implements AgentConfigApplier {

    private final CollectorManager collectorManager;
    private final Scheduler scheduler;
    private final List<Reporter> reporters;
    private final AgentConfig agentConfig;

    public CollectorScheduler(CollectorManager collectorManager,
                              Scheduler scheduler,
                              List<Reporter> reporters,
                              AgentConfig agentConfig) {
        this.collectorManager = collectorManager;
        this.scheduler = scheduler;
        this.reporters = reporters;
        this.agentConfig = agentConfig;
    }

    public void startScheduler(){
        scheduler.start();
    }

    /** Initial schedule from the local configuration, used at startup. */
    public void scheduleCollectors(){

        Duration interval = agentConfig.getMetricDuration();

        for (CollectorRegister register : collectorManager.getCollectors()) {
            if (register.isEnabled()) {
                scheduler.schedule(register.getCollector(), reporters, interval);
            }
        }
    }

    /**
     * Applies a configuration pushed by the server, in place: collectors are
     * enabled, disabled or re-timed without restarting the agent.
     */
    @Override
    public synchronized void apply(RemoteAgentConfig config) {

        for (CollectorRegister register : collectorManager.getCollectors()) {

            String id = register.getCollector().getId();

            RemoteAgentConfig.CollectorConfig desired = config.getCollectors().get(id);

            if (desired == null) {
                // Server did not mention this collector; leave it as-is.
                continue;
            }

            if (!desired.isEnabled()) {
                register.disable();
                scheduler.cancel(register.getCollector());
                continue;
            }

            register.enable();

            int seconds = desired.getIntervalSeconds() > 0
                    ? desired.getIntervalSeconds()
                    : (int) Math.max(1, agentConfig.getMetricDuration().getSeconds());

            scheduler.schedule(register.getCollector(), reporters, Duration.ofSeconds(seconds));
        }
    }

    public void stopScheduler(){
        scheduler.stop();
    }
}
