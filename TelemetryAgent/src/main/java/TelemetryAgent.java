import cli.CommandParser;
import cli.command.Command;

public class TelemetryAgent {

    public static void main(String[] args) {

        CommandParser parser = new CommandParser();

        Command command = parser.parse(args);

        try {
            command.execute();
        } catch (RuntimeException e) {
            System.err.println();
            System.err.println("Error: " + e.getMessage());
            System.err.println();
            System.exit(1);
        }

    }
}
