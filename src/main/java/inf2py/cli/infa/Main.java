package inf2py.cli.infa;

import inf2py.core.Cli;
import inf2py.core.Command;
import java.util.LinkedHashMap;
import java.util.Map;

/** Entry point of inf2py-infa.jar (AD-3, AD-21). */
public final class Main {

    private Main() {
    }

    /** The commands of this jar, in the order they are listed. */
    public static Map<String, Command> commands() {
        Map<String, Command> commands = new LinkedHashMap<>();
        commands.put("extract", new ExtractCommand());
        commands.put("slice", new inf2py.slice.SliceCommand("inf2py-infa"));
        commands.put("find", new inf2py.in.kb.FindCommand());
        return commands;
    }

    public static void main(String[] args) {
        System.exit(Cli.run("inf2py-infa", commands(), args, System.err));
    }
}
