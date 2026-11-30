package agent.collector.memory;

import agent.collector.Collector;
import agent.platform.memory.MemoryProvider;
import agent.platform.memory.MemorySnapshot;
import agent.telemetry.Metric;
import agent.telemetry.MetricUnit;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class MemoryCollector implements Collector {

    private final MemoryProvider memoryProvider;

    public MemoryCollector(MemoryProvider memoryProvider) {
        this.memoryProvider = memoryProvider;
    }

    @Override
    public String getId() {
        return "memory";
    }

    @Override
    public Collection<Metric> collect() {

        MemorySnapshot snapshot = memoryProvider.snapshot();
        Instant now = Instant.now();
        Map<String, String> attributes = Map.of(
                "source", "memory.mxbean"
        );

        double usedMemoryPercentage = percentage(snapshot.getUsedMemory(), snapshot.getTotalMemory());
        double usedSwapPercentage = percentage(snapshot.getUsedSwap(), snapshot.getTotalSwap());


        return List.of(
                new Metric("total.memory", snapshot.getTotalMemory(), MetricUnit.BYTE, now, attributes)
                , new Metric("free.memory", snapshot.getFreeMemory(), MetricUnit.BYTE, now, attributes)
                , new Metric("used.memory", snapshot.getUsedMemory(), MetricUnit.BYTE, now, attributes)
                , new Metric("used.memory.percentage", usedMemoryPercentage, MetricUnit.PERCENT, now, attributes)
                , new Metric("total.swap.memory", snapshot.getTotalSwap(), MetricUnit.BYTE, now, attributes)
                , new Metric("free.swap.memory", snapshot.getFreeSwap(), MetricUnit.BYTE, now, attributes)
                , new Metric("used.swap.memory", snapshot.getUsedSwap(), MetricUnit.BYTE, now, attributes)
                , new Metric("used.swap.percentage", usedSwapPercentage, MetricUnit.PERCENT, now, attributes)
        );

    }

    private static double percentage(long used, long total) {
        if (total <= 0) {
            return 0;
        }
        return (double) used / total * 100;
    }
}
