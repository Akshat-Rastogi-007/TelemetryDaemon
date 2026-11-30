package cli.command;

import agent.launcher.AgentLauncher;
import agent.lifecycle.Agent;
import configuration.AgentConfig;
import configuration.bootstrap.ConfigurationBootstrap;
import exceptions.AgentNotRegisteredException;
import identity.AgentIdentity;
import identity.bootstrap.IdentityBootstrap;
import identity.service.IdentityService;

public class StartCommand implements Command{

    private final String[] args;


    public StartCommand(String[] args) {
        this.args = args;
    }

    @Override
    public void execute() {


        IdentityService identityService = IdentityBootstrap.initialize();

        AgentIdentity agentIdentity = identityService.getIdentity();


        if (agentIdentity.getAgentToken() == null || agentIdentity.getAgentToken().isBlank() ){

            throw new AgentNotRegisteredException(
                    "Agent is not registered. Please run 'telemetry-agent login' first."
            );

        }

        AgentConfig config = ConfigurationBootstrap.initialize(args);

        System.out.println("Starting telemetry agent against " + config.getServerUrl());

        AgentLauncher launcher = new AgentLauncher();

        Agent agent = launcher.launch(config);

        try {

            agent.awaitTermination();

        }
        catch (InterruptedException e){

            Thread.currentThread().interrupt();

            agent.stop();

        }
    }


}
