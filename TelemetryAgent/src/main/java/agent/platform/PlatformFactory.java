package agent.platform;

import agent.platform.cpu.impl.MxBeanCpuProvider;
import agent.platform.disk.impl.FileStoreDIskProvider;
import agent.platform.linux.LinuxPlatform;
import agent.platform.mac.MacPlatform;
import agent.platform.memory.impl.MxBeanMemoryProvider;
import agent.platform.network.NetworkProvider;
import agent.platform.network.impl.ProcNetDevNetworkProvider;
import agent.platform.windows.WindowsPlatform;

import java.lang.management.ManagementFactory;
import com.sun.management.OperatingSystemMXBean;

public class PlatformFactory {

    public Platform create() {

        String os = System.getProperty("os.name").toLowerCase();

        OperatingSystemMXBean osBean =
                (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();

        MxBeanCpuProvider cpuProvider = new MxBeanCpuProvider(osBean);
        MxBeanMemoryProvider memoryProvider = new MxBeanMemoryProvider(osBean);
        FileStoreDIskProvider diskProvider = new FileStoreDIskProvider();

        if (os.contains("linux")) {
            return new LinuxPlatform(cpuProvider, memoryProvider, diskProvider, networkProvider());
        }

        if (os.contains("windows")) {
            return new WindowsPlatform(cpuProvider, memoryProvider, diskProvider);
        }

        if (os.contains("mac")) {
            return new MacPlatform(cpuProvider, memoryProvider, diskProvider);
        }

        throw new UnsupportedOperationException(
                "Unsupported operating system: " + System.getProperty("os.name"));
    }

    /**
     * Network counters are only available from /proc/net/dev, which is Linux-only.
     * Other platforms report no network provider rather than fabricated numbers.
     */
    private NetworkProvider networkProvider() {
        return new ProcNetDevNetworkProvider();
    }
}
