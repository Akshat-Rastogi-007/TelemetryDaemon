package agent.launcher;

import agent.collector.CollectorEngine;
import agent.collector.CollectorInitializer;
import agent.collector.scheduler.CollectorScheduler;
import agent.config.AgentConfigParser;
import agent.connection.ConnectionStateManager;
import agent.heartbeat.HeartbeatInitializer;
import agent.heartbeat.service.HeartbeatService;
import agent.lifecycle.Agent;
import agent.lifecycle.DefaultAgent;
import agent.reporter.Reporter;
import agent.reporter.impl.FileReporter;
import agent.reporter.impl.HttpReporter;
import agent.schedular.DefaultSchedular;
import agent.schedular.Scheduler;
import agent.transport.TransportInitializer;
import agent.telemetry.dispatcher.TelemetryDispatcher;
import configuration.AgentConfig;

import java.nio.file.Paths;
import java.util.List;

public class AgentLauncher {

    public Agent launch(AgentConfig config){

        Scheduler scheduler = new DefaultSchedular();

        ConnectionStateManager connectionStateManager = new ConnectionStateManager();

        TelemetryDispatcher telemetryDispatcher = new TransportInitializer(config).initialize(connectionStateManager);

        List<Reporter> reporters = List.of(
                new FileReporter(Paths.get("logs")),
                new HttpReporter(telemetryDispatcher)
        );

        CollectorEngine collectorEngine = new CollectorInitializer(reporters, config).initialize(scheduler);

        // The heartbeat applies remote config through the collector scheduler,
        // which is only available once the collector engine exists.
        CollectorScheduler collectorScheduler = collectorEngine.getScheduler();

        HeartbeatService heartbeatService = new HeartbeatInitializer(config, connectionStateManager)
                .initialize(new AgentConfigParser(), collectorScheduler);

        Agent agent = new DefaultAgent(config, collectorEngine, heartbeatService);

        registerShutdownHook(agent);

        agent.start();

        return agent;
    }

    private static void registerShutdownHook(Agent agent) {

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.err.println("Stopping telemetry agent…");
            agent.stop();
        }));
    }
}
