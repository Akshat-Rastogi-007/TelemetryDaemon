package agent.platform.network.impl;

import agent.platform.network.NetworkProvider;
import agent.platform.network.NetworkSnapshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Reads cumulative interface counters from /proc/net/dev (Linux).
 * Virtual loopback traffic is excluded so the numbers reflect real link usage.
 */
public class ProcNetDevNetworkProvider implements NetworkProvider {

    private static final Path PROC_NET_DEV = Path.of("/proc/net/dev");

    @Override
    public NetworkSnapshot snapshot() {

        long received = 0;
        long transmitted = 0;

        try {

            List<String> lines = Files.readAllLines(PROC_NET_DEV);

            // Two header lines, then one line per interface.
            for (int i = 2; i < lines.size(); i++) {

                String line = lines.get(i).trim();

                int colon = line.indexOf(':');

                if (colon < 0) {
                    continue;
                }

                String iface = line.substring(0, colon).trim();

                if (iface.equals("lo")) {
                    continue;
                }

                String[] fields = line.substring(colon + 1).trim().split("\\s+");

                if (fields.length < 9) {
                    continue;
                }

                received += Long.parseLong(fields[0]);
                transmitted += Long.parseLong(fields[8]);
            }

        } catch (IOException | NumberFormatException ignored) {
            // Unreadable /proc is treated as "no counters available".
        }

        return new NetworkSnapshot(received, transmitted);
    }
}
