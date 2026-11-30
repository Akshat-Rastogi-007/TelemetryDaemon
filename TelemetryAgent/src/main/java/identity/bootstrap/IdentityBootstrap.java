package identity.bootstrap;

import identity.loader.IdentityLoader;
import identity.service.IdentityService;
import identity.source.file.FileIdentitySource;

import java.nio.file.Path;

public class IdentityBootstrap {

    /**
     * Agent state directory. Defaults to ~/.telemetry and can be redirected with
     * TELEMETRY_HOME, which is what lets several agents (or a container) keep
     * independent identities.
     */
    private static final String HOME_ENV = "TELEMETRY_HOME";

    public static IdentityService initialize(){

        FileIdentitySource identitySource = new FileIdentitySource(identityDirectory());

        IdentityLoader identityLoader = new IdentityLoader(identitySource);

        IdentityService identityService = new IdentityService(identityLoader, identitySource);

        identityService.initialize();

        return identityService;
    }

    private static Path identityDirectory() {

        String override = System.getenv(HOME_ENV);

        if (override != null && !override.isBlank()) {
            return Path.of(override.trim());
        }

        return Path.of(System.getProperty("user.home"), ".telemetry");
    }
}
