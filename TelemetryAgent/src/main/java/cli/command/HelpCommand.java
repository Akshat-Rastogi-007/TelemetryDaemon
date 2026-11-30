package cli.command;

public class HelpCommand implements Command {

    @Override
    public void execute() {
        System.out.println();
        System.out.println("telemetry-agent - self-hosted infrastructure telemetry");
        System.out.println();
        System.out.println("Usage: telemetry-agent <command> [options]");
        System.out.println();
        System.out.println("Commands:");
        System.out.println("  login     Register this machine using a Personal Access Token");
        System.out.println("  start     Start collecting and shipping telemetry");
        System.out.println("  logout    Remove the stored agent credentials");
        System.out.println("  version   Print the agent version");
        System.out.println("  help      Show this help");
        System.out.println();
        System.out.println("Options for 'login' and 'start':");
        System.out.println("  --server=<url>       Telemetry server base URL, e.g. http://localhost:8080");
        System.out.println("  --heartbeat=<secs>   Heartbeat interval in seconds");
        System.out.println("  --metric=<secs>      Metric collection interval in seconds");
        System.out.println();
        System.out.println("Environment:");
        System.out.println("  TELEMETRY_PAT        Personal Access Token (headless login)");
        System.out.println("  TELEMETRY_DEVICE_NAME  Override the hostname reported to the server");
        System.out.println("  TELEMETRY_CONFIG     Path to config.properties (default: config/config.properties)");
        System.out.println();
    }
}
