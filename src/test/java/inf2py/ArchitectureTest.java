package inf2py;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Story 1.1: dependency rules between packages, and no network, script engine, process or AI (AD-1, AD-3, NFR-3, NFR-6). */
public final class ArchitectureTest {

    private static final Pattern IMPORT = Pattern.compile("^import\\s+(static\\s+)?([\\w.]+)", Pattern.MULTILINE);

    private static List<Path> mainSources() throws IOException {
        return Paths2.filesUnder(Paths2.root().resolve("src/main/java"), ".java");
    }

    private static String pkg(Path file) {
        Path main = Paths2.root().resolve("src/main/java");
        return main.relativize(file.getParent()).toString().replace('\\', '.').replace('/', '.');
    }

    public void testOnlyJavaBaseAndJavaXml() throws IOException {
        for (Path file : mainSources()) {
            Matcher m = IMPORT.matcher(Files.readString(file));
            while (m.find()) {
                String imported = m.group(2);
                boolean ok = imported.startsWith("inf2py.") || imported.startsWith("java.lang.")
                        || imported.startsWith("java.util.") || imported.startsWith("java.io.")
                        || imported.startsWith("java.nio.") || imported.startsWith("java.security.")
                        || imported.startsWith("java.text.") || imported.startsWith("java.time.")
                        || imported.startsWith("java.math.") || imported.startsWith("java.nio.charset.")
                        || imported.startsWith("javax.xml.") || imported.startsWith("org.w3c.dom.")
                        || imported.startsWith("org.xml.sax.");
                Check.that(ok, file + " imports " + imported + ", outside java.base and java.xml");
            }
        }
    }

    public void testToolPackagesNeverImportTheOtherTool() throws IOException {
        List<String> infa = List.of("inf2py.cli.infa", "inf2py.in.powercenter", "inf2py.infa");
        List<String> odi = List.of("inf2py.cli.odi", "inf2py.in.odi", "inf2py.odi");
        List<String> common = List.of("inf2py.cli.common", "inf2py.gate", "inf2py.hcm", "inf2py.ready");
        for (Path file : mainSources()) {
            String own = pkg(file);
            String text = Files.readString(file);
            List<List<String>> forbidden = infa.contains(own) ? List.of(odi, common)
                    : odi.contains(own) ? List.of(infa, common)
                    : common.contains(own) ? List.of(infa, odi, List.of("inf2py.in.xml", "inf2py.slice"))
                    : List.of(infa, odi, common);
            for (List<String> group : forbidden) {
                for (String other : group) {
                    Check.that(!text.contains(other + "."), file + " (package " + own + ") uses " + other);
                }
            }
        }
    }

    /** Only the XML adapters know XML (AD-3, with in.xml holding the shared recording wrapper). */
    public void testOnlyXmlAdaptersUseXmlTypes() throws IOException {
        List<String> xmlPackages = List.of("inf2py.in.xml", "inf2py.in.powercenter", "inf2py.in.odi");
        for (Path file : mainSources()) {
            String text = Files.readString(file);
            boolean usesXml = text.contains("org.w3c.dom") || text.contains("javax.xml") || text.contains("org.xml.sax");
            Check.that(!usesXml || xmlPackages.contains(pkg(file)), file + " uses XML types outside the XML adapters");
        }
    }

    public void testNoNetworkScriptEngineProcessOrReflection() throws IOException {
        List<String> banned = List.of("java.net", "javax.script", "ProcessBuilder", "Runtime.getRuntime",
                "java.lang.reflect", "Class.forName", "java.sql", "java.rmi", "javax.naming");
        for (Path file : mainSources()) {
            // String literals are data (an ODI field's Java type is the text "java.sql.Timestamp"), not code.
            String text = Files.readString(file).replaceAll("\"(?:[^\"\\\\]|\\\\.)*\"", "\"\"");
            for (String word : banned) {
                Check.that(!text.contains(word), file + " uses " + word + " (NFR-3, NFR-6, conventions)");
            }
        }
    }
}
