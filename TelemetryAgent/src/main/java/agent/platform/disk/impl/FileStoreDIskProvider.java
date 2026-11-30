package agent.platform.disk.impl;

import agent.platform.disk.DiskProvider;
import agent.platform.disk.DiskSnapshot;

import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.FileSystems;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class FileStoreDIskProvider implements DiskProvider {

    @Override
    public Collection<DiskSnapshot> snapshot() {

        List<DiskSnapshot> snapshots = new ArrayList<>();

        for (FileStore fileStore : FileSystems.getDefault().getFileStores()) {

            try {

                long totalSpace = fileStore.getTotalSpace();
                long usableSpace = fileStore.getUsableSpace();
                long freeSpace = fileStore.getUnallocatedSpace();
                long usedSpace = totalSpace - freeSpace;

                if (totalSpace <= 0) {
                    continue;
                }

                snapshots.add(
                        new DiskSnapshot(
                                fileStore.name(),
                                totalSpace,
                                freeSpace,
                                usableSpace,
                                usedSpace
                        )
                );
            } catch (IOException ignored) {
                // Unreadable mount points are skipped rather than failing the whole collection.
            }
        }

        return snapshots;
    }

}
