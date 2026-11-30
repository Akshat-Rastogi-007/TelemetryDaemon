package agent.collector;

import agent.collector.cpu.CpuCollector;
import agent.collector.disk.DiskCollector;
import agent.collector.manager.CollectorManager;
import agent.collector.memory.MemoryCollector;
import agent.collector.network.NetworkCollector;
import agent.collector.scheduler.CollectorScheduler;
import agent.platform.Platform;
import agent.platform.PlatformFactory;
import agent.platform.network.NetworkProvider;
import agent.reporter.Reporter;
import agent.schedular.Scheduler;
import configuration.AgentConfig;

import java.util.ArrayList;
import java.util.List;

public class CollectorInitializer {

    private final List<Reporter> reporters;
    private final AgentConfig agentConfig;

    public CollectorInitializer(List<Reporter> reporters, AgentConfig agentConfig) {
        this.reporters = reporters;
        this.agentConfig = agentConfig;
    }

    public CollectorEngine initialize(Scheduler scheduler){

        Platform platform = new PlatformFactory().create();

        CollectorManager manager = new CollectorManager();

        List<Collector> collectors = new ArrayList<>(List.of(
                new CpuCollector(platform.cpu()),
                new DiskCollector(platform.disk()),
                new MemoryCollector(platform.memory())
        ));

        NetworkProvider networkProvider = platform.network();

        if (networkProvider != null) {
            collectors.add(new NetworkCollector(networkProvider));
        }

        manager.registerCollector(collectors);

        CollectorScheduler collectorScheduler =
                new CollectorScheduler(manager, scheduler, reporters, agentConfig);

        return new CollectorEngine(collectorScheduler);
    }
}
