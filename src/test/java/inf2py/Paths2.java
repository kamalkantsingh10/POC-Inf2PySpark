package inf2py;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** File helpers for tests: the project root, temporary folders, running a built jar. */
public final class Paths2 {

    private Paths2() {
    }

    /** The project root: the folder holding build.sh. Tests run from it. */
    public static Path root() {
        Path here = Paths.get("").toAbsolutePath();
        while (here != null && !Files.exists(here.resolve("build.sh"))) {
            here = here.getParent();
        }
        if (here == null) {
            throw new IllegalStateException("build.sh not found above the working folder");
        }
        return here;
    }

    /** What people hand over for a group: the inputs/ folder of its group folder. */
    public static Path groupInputs(Path group) {
        return group.resolve("inputs");
    }

    interface Keep {
        boolean keep(String relative);
    }

    static void copyTree(Path from, Path to, Keep keep) throws IOException {
        for (Path p : filesUnder(from, "")) {
            String rel = from.relativize(p).toString().replace('\\', '/');
            if (keep.keep(rel)) {
                Path t = to.resolve(rel);
                Files.createDirectories(t.getParent());
                Files.copy(p, t, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    static Run common(Path root, String... args) throws IOException, InterruptedException {
        return jar("inf2py-common", root, args);
    }

    public static Path temp(String prefix) throws IOException {
        Path base = root().resolve("build/tmp");
        Files.createDirectories(base);
        return Files.createTempDirectory(base, prefix);
    }

    public static List<Path> filesUnder(Path folder, String suffix) throws IOException {
        try (Stream<Path> walk = Files.walk(folder)) {
            return walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(suffix)).sorted()
                    .collect(Collectors.toList());
        }
    }

    /** The result of running a jar as a separate process. */
    public static final class Run {
        public final int exit;
        public final String out;
        public final String err;

        Run(int exit, String out, String err) {
            this.exit = exit;
            this.out = out;
            this.err = err;
        }
    }

    /** Runs {@code java -jar build/<jar>.jar args...} with the given working folder. */
    public static Run jar(String jar, Path workingFolder, String... args) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-jar");
        command.add(root().resolve("build/" + jar + ".jar").toString());
        for (String arg : args) {
            command.add(arg);
        }
        Path outFile = Files.createTempFile(root().resolve("build/tmp"), "out", ".txt");
        Path errFile = Files.createTempFile(root().resolve("build/tmp"), "err", ".txt");
        Process process = new ProcessBuilder(command).directory(workingFolder.toFile())
                .redirectOutput(outFile.toFile()).redirectError(errFile.toFile()).start();
        int exit = process.waitFor();
        String out = Files.readString(outFile);
        String err = Files.readString(errFile);
        Files.delete(outFile);
        Files.delete(errFile);
        return new Run(exit, out, err);
    }
}
