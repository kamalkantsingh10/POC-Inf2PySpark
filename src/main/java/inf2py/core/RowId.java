package inf2py.core;

import java.util.Objects;

/**
 * A Row identifier (AD-8): {@code <estate>::<kind>::<qualified name>}. The qualified name joins names along
 * the kind's parent chain, parent first, with {@code .}; inside a name {@code \}, {@code .} and {@code :} are
 * written {@code \\}, {@code \.} and {@code \:}; exact case is kept. Built only through {@link Kinds}.
 */
public final class RowId {

    public final String estate;
    public final Kind kind;
    /** The qualified name, already escaped. */
    public final String qualified;

    RowId(String estate, Kind kind, String qualified) {
        this.estate = estate;
        this.kind = kind;
        this.qualified = qualified;
    }

    /** The identifier of a child object of this one. */
    public RowId child(String kind, String... names) {
        return Kinds.child(this, kind, names);
    }

    public static String escape(String name) {
        StringBuilder out = new StringBuilder(name.length() + 4);
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '\\' || c == '.' || c == ':') {
                out.append('\\');
            }
            out.append(c);
        }
        return out.toString();
    }

    @Override
    public String toString() {
        return estate + "::" + kind.word + "::" + qualified;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RowId && toString().equals(other.toString());
    }

    @Override
    public int hashCode() {
        return Objects.hash(toString());
    }
}
