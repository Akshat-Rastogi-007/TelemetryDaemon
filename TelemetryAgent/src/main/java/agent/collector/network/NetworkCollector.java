package agent.collector.network;

import agent.collector.Collector;
import agent.platform.network.NetworkProvider;
import agent.platform.network.NetworkSnapshot;
import agent.telemetry.Metric;
import agent.telemetry.MetricUnit;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Emits cumulative byte counters plus a per-second throughput derived from the
 * delta between consecutive samples. The first sample reports zero throughput.
 */
public class NetworkCollector implements Collector {

    private final NetworkProvider networkProvider;

    private long previousReceived = -1;
    private long previousTransmitted = -1;
    private Instant previousTimestamp;

    public NetworkCollector(NetworkProvider networkProvider) {
        this.networkProvider = networkProvider;
    }

    @Override
    public String getId() {
        return "network";
    }

    @Override
    public synchronized Collection<Metric> collect() {

        NetworkSnapshot snapshot = networkProvider.snapshot();
        Instant now = Instant.now();
        Map<String, String> attributes = Map.of("source", "proc.net.dev");

        long elapsedMillis = previousTimestamp == null
                ? 0
                : now.toEpochMilli() - previousTimestamp.toEpochMilli();

        double elapsedSeconds = elapsedMillis / 1000.0;

        double receiveThroughput = throughput(previousReceived, snapshot.getBytesReceived(), elapsedSeconds);
        double transmitThroughput = throughput(previousTransmitted, snapshot.getBytesTransmitted(), elapsedSeconds);

        previousReceived = snapshot.getBytesReceived();
        previousTransmitted = snapshot.getBytesTransmitted();
        previousTimestamp = now;

        return List.of(
                new Metric("network.bytes.received", snapshot.getBytesReceived(), MetricUnit.BYTE, now, attributes),
                new Metric("network.bytes.transmitted", snapshot.getBytesTransmitted(), MetricUnit.BYTE, now, attributes),
                new Metric("network.receive.throughput", receiveThroughput, MetricUnit.BYTES_PER_SECOND, now, attributes),
                new Metric("network.transmit.throughput", transmitThroughput, MetricUnit.BYTES_PER_SECOND, now, attributes)
        );
    }

    private static double throughput(long previous, long current, double elapsedSeconds) {

        if (previous < 0 || elapsedSeconds <= 0) {
            return 0;
        }

        long delta = current - previous;

        // A negative delta means the counters were reset; report no throughput for this sample.
        if (delta < 0) {
            return 0;
        }

        return delta / elapsedSeconds;
    }
}
