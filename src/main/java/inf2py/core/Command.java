package inf2py.core;

import java.util.List;

/** One command of a jar. Returns the exit code: 0 done with no findings, 3 done with findings or errors (AD-21). */
public interface Command {

    /** One line shown in the jar's list of commands. */
    String usage();

    int run(List<String> args) throws UsageException, java.io.IOException;
}
