package inf2py.core;

/** A wrong command line. The command writes nothing and exits with code 2 (AD-21). */
public final class UsageException extends Exception {
    private static final long serialVersionUID = 1L;

    public UsageException(String message) {
        super(message);
    }
}
