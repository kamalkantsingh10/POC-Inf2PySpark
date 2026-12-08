package inf2py.in.xml;

/** One kind of node not read, at one path in one file, with how often it occurs and the first value seen. */
public final class Unread {
    public final String path;
    public final String nodeType;
    public final int count;
    public final String example;

    Unread(String path, String nodeType, int count, String example) {
        this.path = path;
        this.nodeType = nodeType;
        this.count = count;
        this.example = example;
    }
}
