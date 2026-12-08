package inf2py.core;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** The manifest timestamp (AD-9): --timestamp when given, else the current time in UTC, to the second. */
public final class Timestamps {

    private Timestamps() {
    }

    public static String of(Options options) throws UsageException {
        String given = options.get("timestamp", "");
        if (options.has("timestamp") && given.trim().isEmpty()) {
            throw new UsageException("--timestamp needs a non-empty value");
        }
        return options.has("timestamp") ? given : Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
