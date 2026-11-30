package cli.command;

public class VersionCommand implements Command {

    public static final String VERSION = "1.0.0";

    @Override
    public void execute() {
        System.out.println("telemetry-agent " + VERSION);
    }
}
