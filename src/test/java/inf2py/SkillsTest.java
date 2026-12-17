package inf2py;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Story 3.5: agent workflows are edited once under skills/, copied unchanged, put on menus by explicit path (AD-18). */
public final class SkillsTest {

    static final int MAX_LINES = 600;
    /** Names of tools of one AI client, or of installing Python: a workflow must name none (it may only read, write and run). Python runs tools/kb.py only. */
    static final List<String> CLIENT_WORDS = List.of("run_in_terminal", "read_file", "create_file", "insert_edit_into_file",
            "replace_string_in_file", "semantic_search", "file_search", "Bash tool", "Read tool", "Write tool", "Edit tool",
            "WebFetch", "Task tool", "uv run", "pip install", "python3", "python -", "#codebase", "@workspace");

    static Path skills() {
        return Paths2.root().resolve("skills");
    }

    static List<Path> workflowFolders() throws Exception {
        try (Stream<Path> list = Files.list(skills())) {
            return list.filter(Files::isDirectory).sorted().collect(Collectors.toList());
        }
    }

    public void testEveryWorkflowIsCopiedUnchanged() throws Exception {
        Check.that(!workflowFolders().isEmpty(), "skills/ holds agent workflows");
        for (Path folder : workflowFolders()) {
            for (Path f : Paths2.filesUnder(folder, "")) {
                Path copy = Paths2.root().resolve(".agents/skills").resolve(skills().relativize(f));
                Check.that(Files.isRegularFile(copy), "copied: " + copy + " (run ./build.sh skills)");
                Check.that(java.util.Arrays.equals(Files.readAllBytes(f), Files.readAllBytes(copy)),
                        "the copy equals its source: " + copy + " (run ./build.sh skills; edit only under skills/)");
            }
            Path copied = Paths2.root().resolve(".agents/skills").resolve(folder.getFileName());
            for (Path f : Paths2.filesUnder(copied, "")) {
                Check.that(Files.isRegularFile(folder.resolve(copied.relativize(f))), "a copy with no source: " + f);
            }
        }
        Path conventions = skills().resolve("migration-conventions.md");
        Check.that(java.util.Arrays.equals(Files.readAllBytes(conventions),
                Files.readAllBytes(Paths2.root().resolve(".agents/skills/migration-conventions.md"))), "the conventions are copied unchanged");
    }

    public void testWorkflowsAreShortNamedAndNameNoClientTool() throws Exception {
        List<Path> files = new ArrayList<>();
        files.add(skills().resolve("migration-conventions.md"));
        for (Path folder : workflowFolders()) {
            String name = folder.getFileName().toString();
            Check.that(name.startsWith("migration-"), "a workflow is named migration-*: " + name);
            Path skill = folder.resolve("SKILL.md");
            Check.that(Files.isRegularFile(skill), name + " has a SKILL.md");
            Check.contains(Files.readString(skill), "\nname: " + name + "\n", name + "'s frontmatter names it");
            Check.contains(Files.readString(skill), "migration-conventions.md", name + " follows the shared conventions");
            files.addAll(Paths2.filesUnder(folder, ".md"));
        }
        for (Path f : files) {
            String text = Files.readString(f);
            long lines = text.chars().filter(c -> c == '\n').count();
            Check.that(lines < MAX_LINES, f + " is under " + MAX_LINES + " lines: " + lines);
            String lower = text.toLowerCase(Locale.ROOT);
            Check.equal(count(lower, "python "), count(lower, "python tools/kb.py "), f + ": the only Python a workflow runs is tools/kb.py");
            for (String word : CLIENT_WORDS) {
                Check.that(!lower.contains(word.toLowerCase(Locale.ROOT)), f + " names a client tool or Python: " + word);
            }
        }
    }

    public void testMenusNameEachWorkflowByExplicitPath() throws Exception {
        Pattern prompt = Pattern.compile("prompt = \"[^\"]*\\{project-root\\}/\\.agents/skills/([a-z0-9-]+)/SKILL\\.md");
        Map<String, List<String>> onMenu = new HashMap<>();
        for (String agent : List.of("bmad-agent-analyst", "bmad-agent-architect", "bmad-agent-pm", "bmad-agent-dev")) {
            Path override = Paths2.root().resolve("_bmad/custom/" + agent + ".toml");
            Check.that(Files.isRegularFile(override), "menu override for " + agent);
            String text = Files.readString(override);
            Check.that(!text.contains("skill = \""), agent + ": migration items are prompt items, not skill items");
            Matcher m = prompt.matcher(text);
            List<String> named = new ArrayList<>();
            while (m.find()) {
                named.add(m.group(1));
                Check.that(Files.isRegularFile(Paths2.root().resolve(".agents/skills/" + m.group(1) + "/SKILL.md")),
                        agent + " names a workflow that is not in .agents/skills: " + m.group(1));
            }
            Check.equal(count(text, "[[agent.menu]]"), named.size(), agent + ": every menu item names its workflow by path");
            onMenu.put(agent, named);
        }
        for (List<String> named : onMenu.values()) {
            Check.that(named.contains("migration-review"), "migration-review is on every migration agent's menu");
        }
        for (Path folder : workflowFolders()) {
            String name = folder.getFileName().toString();
            boolean somewhere = onMenu.values().stream().anyMatch(l -> l.contains(name));
            Check.that(somewhere, name + " is on an agent's menu");
        }
    }

    static int count(String text, String part) {
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) {
            n++;
        }
        return n;
    }
}
