package agent.schedular;

import agent.collector.Collector;
import agent.reporter.Reporter;

import java.time.Duration;
import java.util.List;

public interface Scheduler {

    void start();

    void stop();

    void schedule(Collector collector, List<Reporter> reporters, Duration interval);

    /**
     * Cancels any schedule for this collector. Used when a collector is disabled
     * remotely, or before re-scheduling it at a new interval.
     */
    void cancel(Collector collector);

    void cancelAll();
}
