package inf2py.hcm;

import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.Layout;
import inf2py.core.Options;
import inf2py.core.UsageException;
import inf2py.gate.GroupFolder;
import inf2py.gate.Records;
import inf2py.gate.Steps;
import inf2py.out.CsvWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code hcm-response --group hcm/<group>} (D129, D135): run by the HCM team once gate 4 has passed. It copies the
 * group's mapping to {@code hcm/<group>/handover/hcm/}: {@code mapping.md}, the document people read, and
 * {@code mapping.csv}, the same rows for the tools. A person gives the folder to the tool's team, who copy it as
 * {@code inputs/hcm/} of their group folder; no step of a tool reads the HCM team's folders.
 */
public final class ResponseCommand implements Command {

    private final PrintStream out;

    public ResponseCommand() {
        this(new PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    public ResponseCommand(PrintStream out) {
        this.out = out;
    }

    @Override
    public String usage() {
        return "hcm-response --group <hcm/group> [--root <project folder>]";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        Options o = new Options(args, Set.of("group", "root"));
        if (!o.positional.isEmpty() || !o.has("group")) {
            throw new UsageException("give --group hcm/<group>");
        }
        GroupFolder group = GroupFolder.open(o.get("group", ""));
        if (!group.hcm) {
            throw new UsageException("hcm-response is run in the HCM team's folder hcm/<group>; got " + o.get("group", ""));
        }
        List<String> changed = Records.check(group, Steps.get("4"));
        if (!changed.isEmpty()) {
            for (String c : changed) {
                out.println("  step 4: " + c);
            }
            out.println("hcm-response " + group.group + ": gate 4 has not passed on the files as they are; nothing written");
            return Cli.FINDINGS;
        }
        // In a folder named as the one it is copied to (<tool>/<group>/inputs/hcm/), and as deep, so that the
        // document's links to the files behind it (written from the project root as ../../<path>) work in both.
        Path to = group.folder.resolve(Layout.HANDOVER).resolve("hcm");
        Path document = group.folder.resolve("mapping.md");
        Path sheet = group.folder.resolve("mapping.csv");
        if (!Files.isRegularFile(document)) {
            out.println("hcm-response " + group.group + ": mapping.md is not assembled: run assemble-doc " + Layout.HCM + group.group
                    + "/mapping.md; nothing written");
            return Cli.FINDINGS;
        }
        Files.createDirectories(to);
        try (java.util.stream.Stream<Path> old = Files.list(to)) {
            for (Path f : (Iterable<Path>) old::iterator) {
                Files.delete(f);
            }
        }
        List<String> copied = new ArrayList<>();
        // The mapping, and the extract request once the HCM team has filled in what will be delivered (D136).
        for (String name : List.of("mapping.md", "mapping.csv", "extract-request.md", "extract-request.csv")) {
            Path from = group.folder.resolve(name);
            if (!Files.isRegularFile(from)) {
                continue;
            }
            if (name.endsWith(".md")) {
                String text = new String(Files.readAllBytes(from), StandardCharsets.UTF_8);
                Files.write(to.resolve(name), text.replace("](../../", "](../../../../").getBytes(StandardCharsets.UTF_8));
            } else {
                Files.copy(from, to.resolve(name));
            }
            copied.add(name);
        }
        out.println("hcm-response " + group.group + ": " + String.join(", ", copied) + " -> " + to);
        out.println("  give this folder to the tool's team, to be copied as <group folder>/" + Layout.HCM_RESPONSE);
        return Cli.OK;
    }
}
