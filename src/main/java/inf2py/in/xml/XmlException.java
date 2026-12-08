package inf2py.in.xml;

/** A source file that is not well-formed XML. The run records it in errors.csv and goes on (AD-6). */
public final class XmlException extends Exception {
    private static final long serialVersionUID = 1L;

    public final String location;

    public XmlException(String message, String location) {
        super(message);
        this.location = location;
    }
}
