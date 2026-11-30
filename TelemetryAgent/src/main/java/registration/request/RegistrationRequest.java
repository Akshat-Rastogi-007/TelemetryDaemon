package registration.request;

import java.util.ArrayList;
import java.util.List;

public class RegistrationRequest {

    private String installationId;
    private String deviceName;
    private float version;
    private String javaVersion;
    private String operatingSystem;
    private String architecture;
    private List<CollectorRequest> collectors = new ArrayList<>();

    public String getInstallationId() {
        return installationId;
    }

    public void setInstallationId(String installationId) {
        this.installationId = installationId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public float getVersion() {
        return version;
    }

    public void setVersion(float version) {
        this.version = version;
    }

    public String getJavaVersion() {
        return javaVersion;
    }

    public void setJavaVersion(String javaVersion) {
        this.javaVersion = javaVersion;
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = operatingSystem;
    }

    public String getArchitecture() {
        return architecture;
    }

    public void setArchitecture(String architecture) {
        this.architecture = architecture;
    }

    public List<CollectorRequest> getCollectors() {
        return collectors;
    }

    public void setCollectors(List<CollectorRequest> collectors) {
        this.collectors = collectors;
    }

    /** Matches the server's CollectorRequestDto: {"id": "cpu", "enabled": true}. */
    public static class CollectorRequest {

        private final String id;
        private final boolean enabled;

        public CollectorRequest(String id, boolean enabled) {
            this.id = id;
            this.enabled = enabled;
        }

        public String getId() {
            return id;
        }

        public boolean isEnabled() {
            return enabled;
        }
    }
}
