package inf2py.core;

/**
 * Where every file lives (decisions D116, D129). The project root holds what is collected and built once, and one
 * folder per team for the work that goes on group by group:
 * <pre>
 *   knowledge/estates/infa/, odi/        every raw export file of the tool, as handed over
 *   knowledge/estates/hcm/               every collected HCM file, with queries/ and ref/
 *   knowledge/kb/infa/, odi/             the Knowledge Base of each tool, written by extract
 *   infa/&lt;group&gt;/, odi/&lt;group&gt;/         one group folder per group of the tool
 *   hcm/&lt;group&gt;/                        the HCM team's folder for one group (step 4)
 *   hcm/master/                          the HCM files every group shares: the mapping sheet, the Fusion column list
 * </pre>
 * A group folder of a tool; the documents people read are at the top:
 * <pre>
 *   &lt;doc&gt;.md                      the assembled documents (groups, handout, as-is, to-be)
 *   source-to-target.csv            the handout as a mapping sheet, written with it (D117)
 *   inputs/supplied/                files people hand over for the group
 *   inputs/answers/                 &lt;name&gt;.answers.md, answers to open questions
 *   inputs/hcm/                     the HCM team's mapping for the group, copied in by a person
 *   handover/r12-columns.csv        the R12 columns of the group, for a person to give to the HCM team
 *   questions/&lt;name&gt;.questions.md the open questions of a CSV output
 *   data/&lt;name&gt;.csv               the steps' CSV outputs (group, handout, r12-list, ...)
 *   parts/&lt;doc&gt;/&lt;nnn&gt;.md          what the agents write the documents from
 *   checks/                         gate findings and records, reviews, audit, progress
 *   slice/&lt;step&gt;/                  each step's slice
 * </pre>
 * The HCM team's folder for a group:
 * <pre>
 *   inputs/r12-columns.csv          the R12 columns to map, copied in by a person
 *   inputs/answers/                 picks.answers.md
 *   matches.csv  candidates.csv     written by the jar
 *   picks.csv  join-paths.csv  picks.questions.md      written by Mary
 *   handover/                       the group's mapping, for a person to give back to the tool's team
 *   checks/                         gate 4's findings and record, audit
 * </pre>
 * A path that starts with {@code knowledge/} or {@code hcm/} is relative to the project root; any other path is
 * relative to the group folder. Forward slashes everywhere.
 */
public final class Layout {

    public static final String KNOWLEDGE = "knowledge/";
    public static final String ESTATES = KNOWLEDGE + "estates/";
    public static final String KB = KNOWLEDGE + "kb/";
    /** The team folder of the HCM team; also the name no tool's estate may have. */
    public static final String HCM_TEAM = "hcm";
    public static final String HCM_FILES = ESTATES + "hcm/";
    public static final String HCM_QUERIES = HCM_FILES + "queries/";
    public static final String HCM_REF = HCM_FILES + "ref/";
    /** Anything else the HCM team has, in any text form: workbooks saved as CSV, old mapping documents, notes. */
    public static final String HCM_EVIDENCE = HCM_FILES + "evidence/";
    public static final String HCM = HCM_TEAM + "/";
    /** The master files of the HCM team, which every group adds to: the mapping sheet, the learned rules. */
    public static final String HCM_SHARED = HCM + "master/";
    /** Built once from the collected HCM files: the Fusion column list and the confidence threshold. */
    public static final String HCM_KB = KB + "hcm/";

    public static final String DATA = "data/";
    public static final String PARTS = "parts/";
    public static final String QUESTIONS = "questions/";
    public static final String CHECKS = "checks/";
    public static final String INPUTS = "inputs/";
    public static final String SUPPLIED = INPUTS + "supplied/";
    public static final String ANSWERS = INPUTS + "answers/";
    /** In a tool's group folder: the HCM team's mapping for the group, copied in by a person. */
    public static final String HCM_RESPONSE = INPUTS + "hcm/";
    /** In the HCM team's group folder: the R12 columns to map, copied in by a person. */
    public static final String R12_REQUEST = INPUTS + "r12-columns.csv";
    /** What a group gives to the other team; a person copies it over. */
    public static final String HANDOVER = "handover/";

    private Layout() {
    }

    /** A step's CSV output, such as {@code data/handout.csv}. */
    public static String data(String csvName) {
        return DATA + csvName;
    }

    /** A document's parts folder, such as {@code parts/handout}. */
    public static String parts(String document) {
        return PARTS + document;
    }

    /** Whether a path is relative to the project root rather than to the group folder. */
    public static boolean fromRoot(String path) {
        return path.startsWith(KNOWLEDGE) || path.startsWith(HCM);
    }

    /** The answers of a document or CSV output, such as {@code inputs/answers/handout.answers.md}. */
    public static String answers(String output) {
        return ANSWERS + output + ".answers.md";
    }

    /** The questions of a CSV output, such as {@code questions/handout-confirmations.questions.md}. */
    public static String questions(String output) {
        return QUESTIONS + output + ".questions.md";
    }

    public static String gateFindings(String step) {
        return CHECKS + "gate-" + step + ".csv";
    }

    public static String record(String step) {
        return CHECKS + "gate-" + step + ".record.csv";
    }

    public static String recordInfo(String step) {
        return CHECKS + "gate-" + step + ".record-info.csv";
    }

    public static String review(String output) {
        return CHECKS + output + ".review.csv";
    }

    public static String audit() {
        return CHECKS + "audit.csv";
    }

    public static String progress(String output) {
        return CHECKS + output + ".progress.csv";
    }

    /**
     * A step output's name as the step table gives it ({@code handout.csv}, {@code handout.parts},
     * {@code handout-confirmations.questions.md}) placed in a tool's group folder.
     */
    public static String place(String name) {
        if (name.endsWith(".parts") || name.endsWith(".parts/")) {
            String doc = name.substring(0, name.indexOf(".parts"));
            return parts(doc) + (name.endsWith("/") ? "/" : "");
        }
        if (name.endsWith(".answers.md")) {
            return ANSWERS + name;
        }
        if (name.endsWith(".questions.md")) {
            return QUESTIONS + name;
        }
        if (name.endsWith(".review.csv") || name.endsWith(".progress.csv")) {
            return CHECKS + name;
        }
        if (name.endsWith(".csv")) {
            return DATA + name;
        }
        return name;
    }
}
