package agent.heartbeat.schedulars;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class DefaultHeartbeatSchedular implements HeartbeatSchedular {

    private final ScheduledExecutorService executor =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "telemetry-heartbeat");
                thread.setDaemon(true);
                return thread;
            });

    private ScheduledFuture<?> future;
    private Runnable task;
    private Duration interval;

    @Override
    public synchronized void schedule(Runnable task, Duration interval) {

        this.task = task;
        this.interval = interval;

        if (future != null) {
            future.cancel(false);
        }

        future = executor.scheduleAtFixedRate(
                task,
                0,
                Math.max(1, interval.getSeconds()),
                TimeUnit.SECONDS
        );
    }

    @Override
    public synchronized void reschedule(Duration newInterval) {

        if (task == null) {
            return;
        }

        long seconds = Math.max(1, newInterval.getSeconds());

        if (this.interval != null && this.interval.getSeconds() == seconds) {
            return;
        }

        this.interval = newInterval;

        if (future != null) {
            future.cancel(false);
        }

        future = executor.scheduleAtFixedRate(task, seconds, seconds, TimeUnit.SECONDS);
    }

    @Override
    public synchronized void stop() {
        if (future != null) {
            future.cancel(false);
        }
        executor.shutdown();
    }
}
