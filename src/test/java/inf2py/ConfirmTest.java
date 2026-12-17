package inf2py;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Story 1.9: the checks behind the confirmation report, run on every build (FR-26, NFR-4). */
public final class ConfirmTest {

    public void testRawCountsEqualParserCountsAndEveryDifferenceIsZero() throws Exception {
        for (String estate : List.of("infa-sample", "infa-sample-2")) {
            Path kb = InfaSharedLayerTest.kb(estate, 3);
            Map<String, Integer> raw = ConfirmReport.rawCounts(Paths2.root().resolve("knowledge/raw-inputs/infa/" + estate));
            Map<String, Integer> foundByTag = new java.util.TreeMap<>();
            for (String[] row : ConfirmReport.rows(kb, "coverage")) {
                if (row[0].equals("prm parameter")) {
                    continue;
                }
                String tag = row[0].contains(" under ") ? row[0].substring(0, row[0].indexOf(" under ")) : row[0];
                foundByTag.merge(tag, Integer.valueOf(row[2]), Integer::sum);
                Check.equal("0", row[5], estate + " " + row[0] + ": found = written + merged");
            }
            Check.equal(raw, foundByTag, estate + ": raw count equals the parser's for every element type, and every type in the files is in coverage.csv");
        }
    }

    public void testRerunsAreByteIdentical() throws Exception {
        for (String estate : List.of("infa-sample", "infa-sample-2")) {
            Path a = Paths2.temp("rerun").resolve(estate);
            Path b = Paths2.temp("rerun").resolve(estate);
            for (Path out : List.of(a, b)) {
                Paths2.jar("inf2py-infa", Paths2.root(), "extract", "knowledge/raw-inputs/infa/" + estate, "--out", out.toString(), "--timestamp", "T");
            }
            Check.equal(List.of(), ConfirmReport.compare(a, b), estate + ": two runs give byte-identical files");
            Check.that(ConfirmReport.count(a) > 40, estate + ": files compared");
        }
    }

    /** A rerun into the same folder (the usual case) replaces its own files and is byte-identical too. */
    public void testRerunIntoTheSameFolder() throws Exception {
        Path a = Paths2.temp("rerun").resolve("infa-sample");
        Path b = Paths2.temp("rerun").resolve("infa-sample");
        Paths2.jar("inf2py-infa", Paths2.root(), "extract", "knowledge/raw-inputs/infa/infa-sample", "--out", a.toString(), "--timestamp", "T");
        Paths2.jar("inf2py-infa", Paths2.root(), "extract", "knowledge/raw-inputs/infa/infa-sample", "--out", a.toString(), "--timestamp", "T");
        Paths2.jar("inf2py-infa", Paths2.root(), "extract", "knowledge/raw-inputs/infa/infa-sample", "--out", b.toString(), "--timestamp", "T");
        Check.equal(List.of(), ConfirmReport.compare(a, b), "extracting twice into one folder equals extracting once");
    }

    /** Story 2.5: the ODI raw counts (text scan) equal the reader's counts, class by class. */
    public void testOdiRawCountsEqualReaderCounts() throws Exception {
        Path kb = OdiExtractTest.sample();
        Map<String, Integer> raw = ConfirmReport.rawOdiCounts(Paths2.root().resolve("knowledge/raw-inputs/odi/odi-sample"));
        Map<String, Integer> found = new java.util.TreeMap<>();
        for (String[] row : ConfirmReport.rows(kb, "coverage")) {
            found.put(row[0], Integer.valueOf(row[2]));
        }
        Check.equal(raw, found, "every class: raw count = reader count, and every class in the files is in coverage.csv");
    }
}
