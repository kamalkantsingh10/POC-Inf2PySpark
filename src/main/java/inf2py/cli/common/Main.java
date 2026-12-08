package inf2py.cli.common;

import inf2py.core.Cli;
import inf2py.core.Command;
import java.util.LinkedHashMap;
import java.util.Map;

/** Entry point of inf2py-common.jar (AD-3, AD-21). */
public final class Main {

    private Main() {
    }

    /** The commands of this jar, in the order they are listed. */
    public static Map<String, Command> commands() {
        Map<String, Command> commands = new LinkedHashMap<>();
        commands.put("gate", new inf2py.gate.GateCommand());
        commands.put("find", new inf2py.in.kb.FindCommand());
        commands.put("assemble-doc", new inf2py.gate.AssembleDocCommand());
        commands.put("hcm-request", new inf2py.hcm.RequestCommand());
        commands.put("hcm-import-fusion", new inf2py.hcm.ImportFusionCommand());
        commands.put("hcm-response", new inf2py.hcm.ResponseCommand());
        commands.put("audit", new inf2py.gate.AuditCommand());
        return commands;
    }

    public static void main(String[] args) {
        System.exit(Cli.run("inf2py-common", commands(), args, System.err));
    }
}
