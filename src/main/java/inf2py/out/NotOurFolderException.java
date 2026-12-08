package inf2py.out;

/** The output folder is not empty and was not written by these jars, so nothing in it is touched (AD-21). */
public final class NotOurFolderException extends Exception {
    private static final long serialVersionUID = 1L;

    public NotOurFolderException(String message) {
        super(message);
    }
}
