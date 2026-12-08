package inf2py.gate;

import inf2py.core.UsageException;
import java.util.List;
import java.util.Map;

/**
 * The step tokens, their order and what each step's agent writes (AD-14, AD-15, AD-16). The outputs are file
 * names inside the group folder: a document is written as {@code <name>.parts/} and joined into {@code <name>.md};
 * a CSV output keeps its questions in {@code <name>.questions.md}. Answers are in {@code <name>.answers.md}, with the
 * group's inputs ({@code inputs/answers/}). Step 4 belongs to the HCM team: it is gated in {@code hcm/<group>}, every
 * other step in the tool's group folder (D129).
 */
public final class Steps {

    /** One step: its token, the steps before it, its documents, its CSV outputs. */
    public static final class Step {
        public final String token;
        public final List<String> previous;
        /** Documents, by name without extension, such as {@code handout}. */
        public final List<String> documents;
        /** CSV files the step writes, with their extension, such as {@code handout.csv}. */
        public final List<String> csvs;
        /** Names whose questions live in {@code <name>.questions.md} (a CSV output's questions). */
        public final List<String> questionFiles;
        /** Whether the step cuts a slice of its own ({@code slice/<token>/}). */
        public final boolean hasSlice;
        /** Whether this version can gate the step. */
        public final boolean built;
        /** Whether the HCM team gates the step, in its own group folder {@code hcm/<group>} (step 4). */
        public final boolean hcm;

        Step(String token, List<String> previous, List<String> documents, List<String> csvs, List<String> questionFiles,
                boolean hasSlice, boolean built) {
            this(token, previous, documents, csvs, questionFiles, hasSlice, built, false);
        }

        Step(String token, List<String> previous, List<String> documents, List<String> csvs, List<String> questionFiles,
                boolean hasSlice, boolean built, boolean hcm) {
            this.token = token;
            this.previous = previous;
            this.documents = documents;
            this.csvs = csvs;
            this.questionFiles = questionFiles;
            this.hasSlice = hasSlice;
            this.built = built;
            this.hcm = hcm;
        }

        /** Every output name that can have questions and answers. */
        public List<String> outputs() {
            List<String> all = new java.util.ArrayList<>(documents);
            for (String q : questionFiles) {
                if (!all.contains(q)) {
                    all.add(q);
                }
            }
            return all;
        }
    }

    public static final List<String> ORDER = List.of("1", "2", "3", "4", "5", "6-design", "6-stories", "6a");

    private static final Map<String, Step> STEPS = Map.of(
            "1", new Step("1", List.of(), List.of("groups"), List.of("group.csv"), List.of(), true, true),
            "2", new Step("2", List.of("1"), List.of("handout"), List.of("handout.csv", "r12-list.csv", "findings.csv"), List.of(), true, true),
            "3", new Step("3", List.of("2"), List.of(), List.of("handout-confirmations.csv", "finding-verdicts.csv"), List.of("handout-confirmations"), true, true),
            "4", new Step("4", List.of(), List.of("mapping", "extract-request"), List.of("mapping.csv", "join-paths.csv", "extract-request.csv"), List.of(), false, true, true),
            "5", new Step("5", List.of("3"), List.of("as-is", "to-be"), List.of("as-is-not-described.csv", "to-be.csv"), List.of(), true, true),
            "6-design", new Step("6-design", List.of("5"), List.of("design"), List.of("design-programs.csv", "design-checklist.csv"), List.of(), true, false),
            "6-stories", new Step("6-stories", List.of("6-design"), List.of("test-plan"), List.of("stories/index.csv", "test-cases.csv"), List.of(), true, false),
            "6a", new Step("6a", List.of("6-stories"), List.of("readiness"), List.of("readiness.csv"), List.of("readiness"), false, false));

    private Steps() {
    }

    /** The step of a token; {@code 7-<story id>} steps come with Epic 7. */
    public static Step get(String token) throws UsageException {
        Step step = STEPS.get(token);
        if (step == null) {
            throw new UsageException("unknown step '" + token + "'; steps: " + String.join(" ", ORDER) + " 7-<story id>");
        }
        return step;
    }

    /** The step whose output this is, by output name (such as {@code handout}), or null. */
    public static Step ofOutput(String output) {
        for (String token : ORDER) {
            Step s = STEPS.get(token);
            if (s.outputs().contains(output)) {
                return s;
            }
        }
        return null;
    }

    /** Marks a step as gated by this version: Epics 4 and 5 add their checks. */
    static boolean built(String token) {
        Step s = STEPS.get(token);
        return s != null && (s.built || Checks.hasChecks(token));
    }
}
