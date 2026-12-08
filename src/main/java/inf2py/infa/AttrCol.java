package inf2py.infa;

/** One XML attribute read into a column: the attribute's name, the column's name and the column's meaning. */
public final class AttrCol {
    public final String attribute;
    public final String column;
    public final String meaning;

    AttrCol(String attribute, String meaning) {
        this.attribute = attribute;
        this.column = attribute.toLowerCase(java.util.Locale.ROOT);
        this.meaning = meaning;
    }
}
