package inf2py;

/** Thrown by a test that cannot run here (for example optional data that is absent). Reported as SKIP. */
public final class SkipException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public SkipException(String reason) {
        super(reason);
    }
}
