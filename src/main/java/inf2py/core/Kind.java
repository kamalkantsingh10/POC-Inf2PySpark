package inf2py.core;

import java.util.Collections;
import java.util.List;

/**
 * One kind of object (AD-8): its word in Row identifiers, the tool it belongs to, the kinds its parent may
 * be, and the labels of the name parts it adds to its parent's qualified name.
 */
public final class Kind {

    /** Parent marker for a kind with no parent: its qualified name starts at its own name parts. */
    public static final String ROOT = "(root)";
    /** Parent marker for an object with no natural parent: its qualified name starts with {@code _global}. */
    public static final String GLOBAL = "_global";

    public final String word;
    public final String tool;
    public final List<String> parents;
    /** Labels of the name parts this kind adds, such as NAME or DBDNAME; may be empty (then the parent's name is used). */
    public final List<String> parts;
    /** Joins the parent's qualified name to this kind's first part. */
    public final String parentSeparator;
    /** Joins this kind's own parts to each other. */
    public final String partSeparator;

    Kind(String word, String tool, List<String> parents, List<String> parts, String parentSeparator,
            String partSeparator) {
        this.word = word;
        this.tool = tool;
        this.parents = Collections.unmodifiableList(parents);
        this.parts = Collections.unmodifiableList(parts);
        this.parentSeparator = parentSeparator;
        this.partSeparator = partSeparator;
    }

    public boolean isRoot() {
        return parents.contains(ROOT);
    }
}
