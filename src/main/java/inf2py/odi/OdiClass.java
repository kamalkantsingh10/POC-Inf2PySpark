package inf2py.odi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How one ODI repository class is read (Epic 2): its table, its kind, the field holding its internal number,
 * which object is its parent, which fields name it, and which internal numbers point at other objects. ODI's
 * internal numbers are used only to find related objects in the same estate, never in Row identifiers (AD-8).
 */
final class OdiClass {

    /** A parent: when {@code field} holds a value, the parent is the object of {@code cls} whose {@code target} field equals it. */
    static final class Parent {
        final String field;
        final String cls;
        final String target;

        Parent(String field, String cls, String target) {
            this.field = field;
            this.cls = cls;
            this.target = target;
        }
    }

    /** A name part: a field's value, the name of an object a field points at, an ordinal among siblings, or the technologies of a function implementation. */
    static final class Name {
        final String field;
        final String refCls;
        final String refTarget;
        final String refName;
        final boolean ordinal;
        final boolean technologies;

        Name(String field, String refCls, String refTarget, String refName, boolean ordinal, boolean technologies) {
            this.field = field;
            this.refCls = refCls;
            this.refTarget = refTarget;
            this.refName = refName;
            this.ordinal = ordinal;
            this.technologies = technologies;
        }
    }

    /** An internal number resolved into a Row identifier column {@code <field>_id}. */
    static final class Ref {
        final String field;
        final String cls;
        final String target;

        Ref(String field, String cls, String target) {
            this.field = field;
            this.cls = cls;
            this.target = target;
        }
    }

    final String cls;
    final String table;
    final String kind;
    /** For SnpTrt: the kind and table of a procedure (TrtType U) differ from a knowledge module's. */
    final String altKind;
    final String altTable;
    final String idField;
    final List<Parent> parents = new ArrayList<>();
    boolean globalFallback;
    final List<Name> names = new ArrayList<>();
    final List<Ref> refs = new ArrayList<>();
    final Map<String, String> meanings = new LinkedHashMap<>();
    String description = "";
    String rowMeaning = "";
    /** True for master-repository classes (topology), whose texts are in SnpMtxt. */
    boolean master;

    OdiClass(String cls, String table, String kind, String idField, String altTable, String altKind) {
        this.cls = cls;
        this.table = table;
        this.kind = kind;
        this.idField = idField;
        this.altTable = altTable;
        this.altKind = altKind;
    }

    OdiClass about(String what, String oneRow) {
        description = what;
        rowMeaning = oneRow;
        return this;
    }

    OdiClass parent(String field, String parentClass) {
        parents.add(new Parent(field, parentClass, null));
        return this;
    }

    OdiClass parent(String field, String parentClass, String targetField) {
        parents.add(new Parent(field, parentClass, targetField));
        return this;
    }

    /** With no parent found, the object has parent _global (AD-8). */
    OdiClass global() {
        globalFallback = true;
        return this;
    }

    OdiClass name(String... fields) {
        for (String f : fields) {
            names.add(new Name(f, null, null, null, false, false));
        }
        return this;
    }

    OdiClass nameFrom(String field, String refClass, String refName) {
        names.add(new Name(field, refClass, null, refName, false, false));
        return this;
    }

    OdiClass ordinal() {
        names.add(new Name(null, null, null, null, true, false));
        return this;
    }

    OdiClass technologies() {
        names.add(new Name(null, null, null, null, false, true));
        return this;
    }

    OdiClass ref(String field, String targetClass) {
        refs.add(new Ref(field, targetClass, null));
        return this;
    }

    OdiClass ref(String field, String targetClass, String targetField) {
        refs.add(new Ref(field, targetClass, targetField));
        return this;
    }

    OdiClass m(String field, String meaning) {
        meanings.put(field, meaning);
        return this;
    }

    OdiClass master() {
        master = true;
        return this;
    }
}
