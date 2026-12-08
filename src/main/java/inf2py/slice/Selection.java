package inf2py.slice;

import inf2py.core.Text;
import inf2py.in.kb.KbFolder;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which objects of a Knowledge Base belong to a slice, and why (AD-11): the {@code group_members} rows.
 * Works on the shared layer only ({@code objects}, {@code dependencies}, AD-4), so it is the same for both tools.
 *
 * <p>From the chosen objects it follows, in this order, until nothing new is found:
 * <ol>
 * <li>every dependency of a member (a mapping's sources, targets, mapplets, reusable transformations, knowledge
 * modules, variables), except that a mapping or ODI mapping is only pulled in when it was chosen or is used by a
 * member mapping (a reusable mapping), never because a member workflow also runs it;</li>
 * <li>every object that runs a member (a session runs a mapping, a workflow runs a session, a scenario is generated
 * from a package or mapping, a package or load plan step runs a scenario), so the group carries its orchestration;
 * a load plan step brings its whole load plan, as a task instance brings its workflow;</li>
 * <li>every descendant of a member (ports, instances, connectors, attributes), through {@code parent_id};</li>
 * <li>every ancestor of a member (folder, project), the ancestor row only;</li>
 * <li>for PowerCenter, the parameter rows of the {@code Global} section and of every section naming a member
 * workflow, worklet or session.</li>
 * </ol>
 * Each object gets the first reason found. Objects named in the selection but not in the Knowledge Base are kept
 * in {@link #missing}.
 */
final class Selection {

    static final String CHOSEN = "chosen";
    /** Reason prefix of a row kept only so the packets can name it: another loader of the group's entities. */
    static final String CONTEXT = "context: ";

    /** Object id to reason, in the order found. */
    final Map<String, String> members = new LinkedHashMap<>();
    /** Ids named by the selection that the Knowledge Base does not hold. */
    final List<String> missing = new ArrayList<>();
    /** The ids the selection named and found. */
    final List<String> chosen = new ArrayList<>();

    private final Map<String, String> kindOf = new HashMap<>();
    private final Map<String, String> parentOf = new HashMap<>();
    private final Map<String, List<String>> childrenOf = new HashMap<>();
    private final Map<String, List<String[]>> depsFrom = new HashMap<>();
    private final Map<String, List<String[]>> depsTo = new HashMap<>();

    private static final Set<String> MAPPING_KINDS = Set.of("mapping", "odi_mapping");
    private static final Set<String> RUNNER_DEPENDENCIES = Set.of("runs_mapping", "runs_task", "runs_scenario",
            "runs_procedure", "scenario_of");
    /**
     * Kinds kept as their own row only: an ODI scenario is generated from a mapping or package, so its steps and
     * tasks repeat logic the group already holds; and what another load plan step's scenario was generated from is
     * not followed (decision D111).
     */
    private static final Set<String> BARE_KINDS = Set.of("odi_scenario");
    private static final Set<String> NAMED_RUNNERS = Set.of("workflow", "worklet", "session");

    Selection(KbFolder kb) throws IOException {
        for (String[] o : kb.rows("objects")) {
            kindOf.put(o[0], o[1]);
            parentOf.put(o[0], o[4]);
            if (!o[4].isEmpty()) {
                childrenOf.computeIfAbsent(o[4], k -> new ArrayList<>()).add(o[0]);
            }
        }
        for (String[] d : kb.rows("dependencies")) {
            depsFrom.computeIfAbsent(d[1], k -> new ArrayList<>()).add(d);
            depsTo.computeIfAbsent(d[2], k -> new ArrayList<>()).add(d);
        }
        for (List<String> children : childrenOf.values()) {
            children.sort(Text::compare);
        }
    }

    boolean known(String id) {
        return kindOf.containsKey(id);
    }

    String kind(String id) {
        return kindOf.getOrDefault(id, "");
    }

    String parent(String id) {
        return parentOf.getOrDefault(id, "");
    }

    List<String> children(String id) {
        return childrenOf.getOrDefault(id, Collections.emptyList());
    }

    /** A group: the chosen mappings, their dependencies, what runs them, and so on (see the class comment). */
    void group(List<String> chosenIds, KbFolder kb) throws IOException {
        for (String id : chosenIds) {
            if (known(id)) {
                chosen.add(id);
                add(id, CHOSEN);
            } else {
                missing.add(id);
            }
        }
        Deque<String> work = new ArrayDeque<>(members.keySet());
        while (!work.isEmpty()) {
            String id = work.poll();
            for (String[] d : BARE_KINDS.contains(kind(id)) ? Collections.<String[]>emptyList()
                    : depsFrom.getOrDefault(id, Collections.emptyList())) {
                String to = d[2];
                if (!known(to) || members.containsKey(to)) {
                    continue;
                }
                if (MAPPING_KINDS.contains(kind(to)) && !(MAPPING_KINDS.contains(kind(id)) && d[3].equals("uses_mapping"))) {
                    continue;
                }
                add(to, "dependency " + d[3] + " of " + id);
                work.add(to);
            }
            for (String[] d : depsTo.getOrDefault(id, Collections.emptyList())) {
                String from = d[1];
                if (RUNNER_DEPENDENCIES.contains(d[3]) && known(from) && !members.containsKey(from)) {
                    add(from, "runs " + id + " (" + d[3] + ")");
                    work.add(from);
                }
            }
            // A runner's container (the workflow holding a task instance, the load plan holding a step, however deep)
            // belongs to the group with all it holds.
            String parent = kind(id).equals("odi_load_plan_step") ? loadPlanOf(id) : parent(id);
            if (members.get(id).startsWith("runs ") && known(parent) && !members.containsKey(parent)
                    && isContainer(kind(parent))) {
                add(parent, "holds " + id);
                work.add(parent);
            }
            // Everything a member holds is a member, and its dependencies are followed too (an ODI physical node
            // uses a knowledge module; a mapping's instance points at a reusable transformation).
            for (String child : BARE_KINDS.contains(kind(id)) ? Collections.<String>emptyList() : children(id)) {
                if (!members.containsKey(child)) {
                    add(child, "part of " + id);
                    work.add(child);
                }
            }
        }
        closeDescendantsAndAncestors();
        addParameters(kb);
        addEntityContext(kb);
    }

    /**
     * The other mappings and workflows that load an entity the group loads, as bare rows (nothing below them, no
     * dependency followed), so a packet that names them can cite them (decision D75).
     */
    private void addEntityContext(KbFolder kb) throws IOException {
        for (String[] e : kb.rows("entities")) {
            boolean ours = false;
            for (String m : e[2].isEmpty() ? new String[0] : e[2].split("\\|")) {
                ours |= chosen.contains(m);
            }
            if (!ours) {
                continue;
            }
            for (String list : List.of(e[2], e[3])) {
                for (String id : list.isEmpty() ? new String[0] : list.split("\\|")) {
                    if (known(id) && !members.containsKey(id)) {
                        add(id, CONTEXT + "also loads " + e[0] + ", not chosen");
                    }
                }
            }
        }
    }

    /** Named rows and what they depend on (step 7, {@code --rows}). */
    void rows(List<String> ids) {
        for (String id : ids) {
            if (known(id)) {
                chosen.add(id);
                add(id, CHOSEN);
            } else {
                missing.add(id);
            }
        }
        Deque<String> work = new ArrayDeque<>(members.keySet());
        while (!work.isEmpty()) {
            String id = work.poll();
            for (String[] d : depsFrom.getOrDefault(id, Collections.emptyList())) {
                if (known(d[2]) && !members.containsKey(d[2])) {
                    add(d[2], "dependency " + d[3] + " of " + id);
                    work.add(d[2]);
                }
            }
        }
        closeDescendantsAndAncestors();
    }

    /** Source columns and their lineage (step 4, {@code --r12-list}): objects come from the caller. */
    void lineage(Map<String, String> objectsWithReasons) {
        for (Map.Entry<String, String> e : objectsWithReasons.entrySet()) {
            if (known(e.getKey())) {
                if (e.getValue().equals(CHOSEN)) {
                    chosen.add(e.getKey());
                }
                add(e.getKey(), e.getValue());
            } else if (e.getValue().equals(CHOSEN)) {
                missing.add(e.getKey());
            }
        }
        // Ancestors only: a source table's own row, not every column of it.
        for (String id : new ArrayList<>(members.keySet())) {
            addAncestors(id);
        }
    }

    void addMissing(String id) {
        missing.add(id);
    }

    private void closeDescendantsAndAncestors() {
        for (String id : new ArrayList<>(members.keySet())) {
            for (String child : descendants(id)) {
                if (!members.containsKey(child)) {
                    add(child, "part of " + id);
                }
            }
        }
        for (String id : new ArrayList<>(members.keySet())) {
            addAncestors(id);
        }
    }

    private void addAncestors(String id) {
        String child = id;
        String parent = parent(id);
        while (known(parent)) {
            if (!members.containsKey(parent)) {
                add(parent, "parent of " + child);
            }
            child = parent;
            parent = parent(parent);
        }
    }

    private void addParameters(KbFolder kb) throws IOException {
        if (!kb.has("parameters")) {
            return;
        }
        Set<String> names = new LinkedHashSet<>();
        for (Map.Entry<String, String> e : members.entrySet()) {
            if (NAMED_RUNNERS.contains(kind(e.getKey()))) {
                String id = e.getKey();
                int cut = id.lastIndexOf('.');
                names.add(cut < 0 ? id : unescape(id.substring(cut + 1)));
            }
        }
        int section = kb.def("parameters").index("section");
        for (String[] p : kb.rows("parameters")) {
            String s = p[section];
            boolean ours = s.equals("Global");
            for (String token : s.split("[.:\\[\\]]")) {
                ours |= names.contains(token);
            }
            if (ours && !members.containsKey(p[0])) {
                add(p[0], "parameter section " + s);
            }
        }
    }

    private static String unescape(String part) {
        return part.replace("\\.", ".").replace("\\:", ":").replace("\\\\", "\\");
    }

    /** The load plan a load plan step belongs to, through its parent steps; empty when none is found. */
    private String loadPlanOf(String step) {
        String at = parent(step);
        while (known(at) && kind(at).equals("odi_load_plan_step")) {
            at = parent(at);
        }
        return known(at) && kind(at).equals("odi_load_plan") ? at : "";
    }

    private List<String> descendants(String id) {
        List<String> out = new ArrayList<>();
        if (BARE_KINDS.contains(kind(id))) {
            return out;
        }
        Deque<String> work = new ArrayDeque<>(children(id));
        while (!work.isEmpty()) {
            String c = work.poll();
            out.add(c);
            work.addAll(children(c));
        }
        return out;
    }

    private static boolean isContainer(String kind) {
        return kind.equals("workflow") || kind.equals("worklet") || kind.equals("odi_package")
                || kind.equals("odi_load_plan") || kind.equals("odi_scenario");
    }

    private void add(String id, String reason) {
        members.putIfAbsent(id, reason);
    }
}
