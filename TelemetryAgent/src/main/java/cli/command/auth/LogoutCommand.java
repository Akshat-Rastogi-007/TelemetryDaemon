package cli.command.auth;

import cli.command.Command;
import identity.bootstrap.IdentityBootstrap;
import identity.service.IdentityService;

public class LogoutCommand implements Command {

    @Override
    public void execute() {

        IdentityService identityService = IdentityBootstrap.initialize();

        if (!identityService.getIdentity().getAgentToken().isBlank()) {
            identityService.logout();
        }

        System.out.println();
        System.out.println("Agent credentials removed from this machine.");
        System.out.println("Run 'telemetry-agent login' to register again.");
        System.out.println();
    }
}
