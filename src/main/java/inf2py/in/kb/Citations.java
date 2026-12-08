package inf2py.in.kb;

/** The [kb:] citation form (AD-13): inside a citation ']' is written '\]' and '\' is written '\\'. */
public final class Citations {

    private Citations() {
    }

    public static String kb(String rowId) {
        return "[kb:" + escape(rowId) + "]";
    }

    public static String escape(String text) {
        return text.replace("\\", "\\\\").replace("]", "\\]");
    }
}
