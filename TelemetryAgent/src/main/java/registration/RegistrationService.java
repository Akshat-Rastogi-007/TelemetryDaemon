package registration;

import configuration.AgentConfig;
import exceptions.RegistrationException;
import identity.AgentIdentity;
import identity.service.IdentityService;
import registration.client.RegistrationClient;
import registration.request.RegistrationRequest;
import registration.response.RegistrationResponse;

import java.io.Console;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

public class RegistrationService {

    /**
     * Env vars let the agent run headless (systemd / Docker), where System.console()
     * is null. The interactive prompt remains the default for local use.
     */
    private static final String PAT_ENV = "TELEMETRY_PAT";
    private static final String DEVICE_NAME_ENV = "TELEMETRY_DEVICE_NAME";

    private final RegistrationClient client;
    private final IdentityService identityService;
    private final AgentConfig agentConfig;

    public RegistrationService(RegistrationClient client, IdentityService identityService, AgentConfig agentConfig) {
        this.client = client;
        this.identityService = identityService;
        this.agentConfig = agentConfig;
    }


    public void authenticate(){

        String personalAccessToken = resolvePersonalAccessToken();

        if (personalAccessToken == null || personalAccessToken.isBlank()) {
            throw new RegistrationException("PAT token is not correct, kindly try again");
        }

        RegistrationRequest registrationClientObject = getRegistrationClientObject();

        RegistrationResponse registrationResponse = client.register(registrationClientObject, personalAccessToken, agentConfig);

        identityService.updateAgentToken(registrationResponse.getAgentToken()
                , registrationResponse.getAgentId());

    }


    private String resolvePersonalAccessToken() {

        String fromEnv = System.getenv(PAT_ENV);

        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }

        Console console = System.console();

        if (console == null) {
            throw new RegistrationException(
                    "No console available. Set the " + PAT_ENV
                            + " environment variable to register non-interactively."
            );
        }

        char[] patChars = console.readPassword(
                "Enter your Personal Access Token (PAT): "
        );

        return new String(patChars);

    }


    private RegistrationRequest getRegistrationClientObject(){

        AgentIdentity identity = identityService.getIdentity();

        RegistrationRequest request = new RegistrationRequest();

        request.setInstallationId(identity.getInstallationId());

        request.setDeviceName(resolveDeviceName());

        request.setVersion(agentConfig.getVersion());

        request.setJavaVersion(System.getProperty("java.version"));
        request.setOperatingSystem(System.getProperty("os.name") + " " + System.getProperty("os.version"));
        request.setArchitecture(System.getProperty("os.arch"));
        request.setCollectors(collectors());

        return request;
    }

    /**
     * Reports the collectors this platform actually supports, so the server has
     * something to enable/disable and re-time later.
     */
    private List<RegistrationRequest.CollectorRequest> collectors() {

        List<RegistrationRequest.CollectorRequest> collectors = new ArrayList<>();

        collectors.add(new RegistrationRequest.CollectorRequest("cpu", true));
        collectors.add(new RegistrationRequest.CollectorRequest("memory", true));
        collectors.add(new RegistrationRequest.CollectorRequest("disk", true));

        // Network counters come from /proc/net/dev, which is Linux-only.
        if (System.getProperty("os.name").toLowerCase().contains("linux")) {
            collectors.add(new RegistrationRequest.CollectorRequest("network", true));
        }

        return collectors;
    }

    private String resolveDeviceName() {

        String fromEnv = System.getenv(DEVICE_NAME_ENV);

        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }

        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "unknown-host";
        }
    }

}
