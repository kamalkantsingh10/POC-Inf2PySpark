package inf2py.odi;

import java.util.ArrayList;
import java.util.List;

/** What the ODI reader may read: the declared classes and their fields (used by in.odi, which knows XML). */
public final class OdiSchema {

    private OdiSchema() {
    }

    /** The declared fields of a class, or null when the class is not read (then it is reported as not read). */
    public static List<String> declaredFields(String cls) {
        if (!OdiSpecs.CLASSES.containsKey(cls) && !OdiSpecs.TEXT_CLASSES.contains(cls) && !cls.equals(OdiSpecs.SUMMARY_CLASS)
                && !cls.equals(OdiSpecs.XREF_CLASS)) {
            return null;
        }
        List<String> out = new ArrayList<>();
        for (String[] f : OdiFields.FIELDS.getOrDefault(cls, List.of())) {
            out.add(f[0]);
        }
        return out;
    }
}
