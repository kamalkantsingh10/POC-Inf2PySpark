package inf2py;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Story 1.1: three jars from one source tree, each with only its own packages (AD-3, AD-22). */
public final class BuildTest {

    private static final List<String> SHARED = List.of("inf2py/core", "inf2py/shared", "inf2py/out", "inf2py/in/kb");

    private static TreeSet<String> packages(String jar) throws IOException {
        TreeSet<String> found = new TreeSet<>();
        try (JarFile file = new JarFile(Paths2.root().resolve("build/" + jar + ".jar").toFile())) {
            Enumeration<JarEntry> entries = file.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (name.endsWith(".class")) {
                    found.add(name.substring(0, name.lastIndexOf('/')));
                }
            }
        }
        return found;
    }

    private static void onlyAllowed(String jar, List<String> own) throws IOException {
        List<String> allowed = new ArrayList<>(SHARED);
        allowed.addAll(own);
        for (String pkg : packages(jar)) {
            Check.that(allowed.contains(pkg), jar + " holds package " + pkg + ", which is not one of " + allowed);
        }
    }

    public void testThreeJarsExist() {
        for (String jar : List.of("inf2py-infa", "inf2py-odi", "inf2py-common")) {
            Check.that(Files.isRegularFile(Paths2.root().resolve("build/" + jar + ".jar")), jar + ".jar is built");
        }
    }

    public void testInfaJarHoldsOnlyItsPackages() throws IOException {
        onlyAllowed("inf2py-infa", List.of("inf2py/in/xml", "inf2py/slice", "inf2py/cli/infa", "inf2py/in/powercenter", "inf2py/infa"));
        Check.that(packages("inf2py-infa").contains("inf2py/cli/infa"), "infa jar has its entry point");
    }

    public void testOdiJarHoldsOnlyItsPackages() throws IOException {
        onlyAllowed("inf2py-odi", List.of("inf2py/in/xml", "inf2py/slice", "inf2py/cli/odi", "inf2py/in/odi", "inf2py/odi"));
        Check.that(packages("inf2py-odi").contains("inf2py/cli/odi"), "odi jar has its entry point");
    }

    public void testCommonJarHoldsOnlyItsPackages() throws IOException {
        onlyAllowed("inf2py-common", List.of("inf2py/cli/common", "inf2py/gate", "inf2py/hcm", "inf2py/ready"));
        Check.that(packages("inf2py-common").contains("inf2py/cli/common"), "common jar has its entry point");
    }

    /** Every main source file sits in a package that some jar carries, so nothing is compiled and then lost. */
    public void testEveryMainPackageIsInAJar() throws IOException {
        TreeSet<String> inJars = new TreeSet<>();
        for (String jar : List.of("inf2py-infa", "inf2py-odi", "inf2py-common")) {
            inJars.addAll(packages(jar));
        }
        Path main = Paths2.root().resolve("src/main/java");
        try (Stream<Path> walk = Files.walk(main)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList())) {
                String pkg = main.relativize(file.getParent()).toString().replace('\\', '/');
                Check.that(inJars.contains(pkg), file + " is in package " + pkg + ", which no jar carries");
            }
        }
    }

    public void testBuildScriptsListTheSamePackages() throws IOException {
        String sh = Files.readString(Paths2.root().resolve("build.sh"));
        String cmd = Files.readString(Paths2.root().resolve("build.cmd")).replace('\\', '/');
        for (String var : List.of("SHARED_PKGS", "INFA_PKGS", "ODI_PKGS", "COMMON_PKGS")) {
            Check.equal(line(sh, var + "=\""), line(cmd, "set " + var + "="), var + " in build.sh and build.cmd");
        }
        Check.contains(sh, "javac --release 11", "build.sh compiles for Java 11");
        Check.contains(cmd, "javac --release 11", "build.cmd compiles for Java 11");
        Check.contains(sh, "VERSION=" + inf2py.core.Version.VALUE, "build.sh version matches Version.VALUE");
        Check.contains(cmd, "set VERSION=" + inf2py.core.Version.VALUE, "build.cmd version matches Version.VALUE");
    }

    /** The package list after the variable, with %X% / $X references written the same way. */
    private static String line(String text, String start) {
        for (String l : text.split("\n")) {
            String t = l.trim();
            if (t.startsWith(start)) {
                return t.substring(start.length()).replace("\"", "").replaceAll("[%$]([A-Z_]+)%?", "<$1>").trim();
            }
        }
        throw new AssertionError("no line starting " + start);
    }
}
