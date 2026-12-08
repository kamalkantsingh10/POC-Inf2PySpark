package inf2py.odi;

import java.util.Collections;
import java.util.Map;

/**
 * One ODI repository object as read from an export: its class, where it was, and the values of its declared
 * fields. ODI's null (no value) is the value ""; a text field holding the word null in CDATA keeps it (D49).
 */
public final class OdiRecord {

    public final String cls;
    public final String file;
    /** The object's place among the objects of its file, from 1. */
    public final int position;
    public final Map<String, String> values;

    public OdiRecord(String cls, String file, int position, Map<String, String> values) {
        this.cls = cls;
        this.file = file;
        this.position = position;
        this.values = Collections.unmodifiableMap(values);
    }

    public String get(String field) {
        String v = values.get(field);
        return v == null ? "" : v;
    }
}
