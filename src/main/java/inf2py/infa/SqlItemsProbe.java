package inf2py.infa;

import java.util.List;

/** Test access to the select-list splitting of {@link SqlItems}, which is package-private. */
public final class SqlItemsProbe {

    private SqlItemsProbe() {
    }

    public static List<String> split(String sql) {
        return SqlItems.selectList(sql);
    }

    public static String note(String item, String port) {
        return SqlItems.plainNote(item, port);
    }
}
