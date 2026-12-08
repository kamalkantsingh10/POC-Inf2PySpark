package inf2py;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/** Story 1.1: a jar with no arguments or an unknown command prints its commands, exits 2, writes nothing. */
public final class CliTest {

    private static long entries(Path folder) throws java.io.IOException {
        try (Stream<Path> list = Files.list(folder)) {
            return list.count();
        }
    }

    public void testNoArgumentsAndUnknownCommand() throws Exception {
        for (String jar : List.of("inf2py-infa", "inf2py-odi", "inf2py-common")) {
            Path dir = Paths2.temp("cli");
            Paths2.Run none = Paths2.jar(jar, dir);
            Check.equal(2, none.exit, jar + " with no arguments exits 2");
            Check.contains(none.err, "usage: java -jar " + jar + ".jar", jar + " prints its usage");
            Paths2.Run unknown = Paths2.jar(jar, dir, "no-such-command", "x");
            Check.equal(2, unknown.exit, jar + " with an unknown command exits 2");
            Check.contains(unknown.err, "unknown command 'no-such-command'", jar + " names the unknown command");
            Check.equal(0L, entries(dir), jar + " wrote nothing");
        }
    }
}
