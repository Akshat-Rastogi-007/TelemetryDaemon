package agent.platform.network;

public class NetworkSnapshot {

    private final long bytesReceived;
    private final long bytesTransmitted;

    public NetworkSnapshot(long bytesReceived, long bytesTransmitted) {
        this.bytesReceived = bytesReceived;
        this.bytesTransmitted = bytesTransmitted;
    }

    public long getBytesReceived() {
        return bytesReceived;
    }

    public long getBytesTransmitted() {
        return bytesTransmitted;
    }
}
