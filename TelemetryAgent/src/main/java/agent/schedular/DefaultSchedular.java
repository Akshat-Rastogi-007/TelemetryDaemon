package agent.schedular;

import agent.collector.Collector;
import agent.reporter.Reporter;
import agent.telemetry.Metric;
import agent.telemetry.TelemetryBatch;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class DefaultSchedular implements Scheduler {

    /**
     * Collection runs on its own pool so a slow HTTP send for one collector never
     * stalls the others.
     */
    private final ScheduledExecutorService executor =
            Executors.newScheduledThreadPool(4, runnable -> {
                Thread thread = new Thread(runnable, "telemetry-collector");
                thread.setDaemon(true);
                return thread;
            });

    /** Live handles so a collector can be cancelled or rescheduled in place. */
    private final Map<String, ScheduledFuture<?>> running = new ConcurrentHashMap<>();

    @Override
    public void start() {
        // Individual collectors are scheduled via schedule(...).
    }

    @Override
    public void stop() {
        cancelAll();
        executor.shutdownNow();
    }

    @Override
    public void schedule(Collector collector, List<Reporter> reporters, Duration interval) {

        cancel(collector);

        long seconds = Math.max(1, interval.getSeconds());

        ScheduledFuture<?> future = executor.scheduleAtFixedRate(
                () -> collectOnce(collector, reporters),
                0,
                seconds,
                TimeUnit.SECONDS);

        running.put(collector.getId(), future);
    }

    @Override
    public void cancel(Collector collector) {

        ScheduledFuture<?> future = running.remove(collector.getId());

        if (future != null) {
            future.cancel(false);
        }
    }

    @Override
    public void cancelAll() {
        running.values().forEach(future -> future.cancel(false));
        running.clear();
    }

    private void collectOnce(Collector collector, List<Reporter> reporters) {

        try {

            Collection<Metric> metrics = collector.collect();

            TelemetryBatch batch = new TelemetryBatch(
                    collector.getId(),
                    Instant.now(),
                    metrics
            );

            for (Reporter reporter : reporters) {
                reporter.report(batch);
            }

        } catch (Exception e) {
            System.err.println(
                    "Collector '" + collector.getId() + "' failed: " + e.getMessage());
        }
    }
}
