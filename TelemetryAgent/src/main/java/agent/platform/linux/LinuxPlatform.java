package agent.platform.linux;

import agent.platform.Platform;
import agent.platform.cpu.CpuProvider;
import agent.platform.disk.DiskProvider;
import agent.platform.memory.MemoryProvider;
import agent.platform.network.NetworkProvider;

public class LinuxPlatform implements Platform {

    private final CpuProvider cpuProvider;
    private final MemoryProvider memoryProvider;
    private final DiskProvider diskProvider;
    private final NetworkProvider networkProvider;

    public LinuxPlatform(CpuProvider cpuProvider,
                         MemoryProvider memoryProvider,
                         DiskProvider diskProvider,
                         NetworkProvider networkProvider) {
        this.cpuProvider = cpuProvider;
        this.memoryProvider = memoryProvider;
        this.diskProvider = diskProvider;
        this.networkProvider = networkProvider;
    }

    @Override
    public String getId() {
        return "linux";
    }

    @Override
    public CpuProvider cpu() {
        return cpuProvider;
    }

    @Override
    public MemoryProvider memory() {
        return memoryProvider;
    }

    @Override
    public DiskProvider disk() {
        return diskProvider;
    }

    @Override
    public NetworkProvider network() {
        return networkProvider;
    }
}
