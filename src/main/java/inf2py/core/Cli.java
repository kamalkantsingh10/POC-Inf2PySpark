package inf2py.core;

import java.io.IOException;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Runs one command of a jar (AD-21). Exit codes: 0 done with no findings, 2 wrong usage (nothing written),
 * 3 done with findings or errors. A missing or unknown command prints the jar's commands and exits 2.
 */
public final class Cli {

    public static final int OK = 0;
    public static final int USAGE = 2;
    public static final int FINDINGS = 3;

    private Cli() {
    }

    public static int run(String jarName, Map<String, Command> commands, String[] args, PrintStream err) {
        if (args.length == 0 || !commands.containsKey(args[0])) {
            if (args.length > 0) {
                err.println(jarName + ": unknown command '" + args[0] + "'");
            }
            printCommands(jarName, commands, err);
            return USAGE;
        }
        Command command = commands.get(args[0]);
        List<String> rest = Arrays.asList(args).subList(1, args.length);
        try {
            return command.run(rest);
        } catch (UsageException e) {
            err.println(jarName + " " + args[0] + ": " + e.getMessage());
            err.println("usage: java -jar " + jarName + ".jar " + command.usage());
            return USAGE;
        } catch (IOException e) {
            err.println(jarName + " " + args[0] + ": " + e.getMessage());
            return FINDINGS;
        }
    }

    private static void printCommands(String jarName, Map<String, Command> commands, PrintStream err) {
        err.println("usage: java -jar " + jarName + ".jar <command> ...");
        if (commands.isEmpty()) {
            err.println("commands: none yet in this version (" + Version.VALUE + ")");
            return;
        }
        err.println("commands:");
        for (Command command : commands.values()) {
            err.println("  " + command.usage());
        }
    }
}
