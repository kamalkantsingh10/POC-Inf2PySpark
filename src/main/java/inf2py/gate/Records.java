package inf2py.gate;

import inf2py.core.Layout;
import inf2py.core.Estate;
import inf2py.out.CsvWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gate records (AD-14): {@code gate-<step>.record.csv} ({@code file, sha256}, sorted by file) for every file in the
 * step's fingerprint scope, and {@code gate-<step>.record-info.csv} ({@code step, gated_on, record_hash}). The record
 * hash is the SHA-256 of the record file, which holds no date, so gating unchanged files again gives the same hash.
 */
public final class Records {

    private Records() {
    }

    static String recordFile(String token) {
        return Layout.record(token);
    }

    static String infoFile(String token) {
        return Layout.recordInfo(token);
    }

    /** The current fingerprints of a step's scope. */
    static Map<String, String> current(GroupFolder group, Steps.Step step) throws IOException {
        Checks citations = new Checks(group, step);
        citations.collectCitations();
        return group.fingerprints(group.scope(step, citations.citedSupplied));
    }

    /** Writes the record and its info; returns the record hash. */
    static String write(GroupFolder group, Steps.Step step, Map<String, String> fingerprints, String date) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (Map.Entry<String, String> e : fingerprints.entrySet()) {
            rows.add(new String[] {e.getKey(), e.getValue()});
        }
        Path record = group.resolve(recordFile(step.token));
        CsvWriter.write(record, List.of("file", "sha256"), rows);
        String hash = Estate.sha256(Files.readAllBytes(record));
        List<String[]> info = new ArrayList<>();
        info.add(new String[] {step.token, date, hash});
        CsvWriter.write(group.resolve(infoFile(step.token)), List.of("step", "gated_on", "record_hash"), info);
        return hash;
    }

    /** Removes a step's record, so a failing gate never leaves an earlier record standing. */
    static void remove(GroupFolder group, Steps.Step step) throws IOException {
        Files.deleteIfExists(group.resolve(recordFile(step.token)));
        Files.deleteIfExists(group.resolve(infoFile(step.token)));
    }

    /** The recorded fingerprints, or null when there is no record. */
    static Map<String, String> recorded(GroupFolder group, Steps.Step step) throws IOException {
        if (!group.exists(recordFile(step.token))) {
            return null;
        }
        Map<String, String> out = new LinkedHashMap<>();
        for (String[] r : Checks.body(group.resolve(recordFile(step.token)))) {
            if (r.length == 2) {
                out.put(r[0], r[1]);
            }
        }
        return out;
    }

    /** The record hash written in the info file, or empty. */
    public static String recordHash(GroupFolder group, String token) throws IOException {
        List<String[]> info = Checks.body(group.resolve(infoFile(token)));
        return info.isEmpty() || info.get(0).length < 3 ? "" : info.get(0)[2];
    }

    /** The date the step was gated on, or empty. */
    public static String gatedOn(GroupFolder group, String token) throws IOException {
        List<String[]> info = Checks.body(group.resolve(infoFile(token)));
        return info.isEmpty() || info.get(0).length < 3 ? "" : info.get(0)[1];
    }

    /**
     * What differs between a step's record and its files now: empty when the record exists, its info matches it,
     * and nothing in scope changed, was removed or was added.
     */
    public static List<String> check(GroupFolder group, Steps.Step step) throws IOException {
        List<String> out = new ArrayList<>();
        Map<String, String> recorded = recorded(group, step);
        if (recorded == null) {
            out.add("not gated: " + recordFile(step.token) + " does not exist");
            return out;
        }
        String hash = Estate.sha256(Files.readAllBytes(group.resolve(recordFile(step.token))));
        if (!hash.equals(recordHash(group, step.token))) {
            out.add(infoFile(step.token) + " does not match " + recordFile(step.token));
        }
        Map<String, String> now = current(group, step);
        for (Map.Entry<String, String> e : recorded.entrySet()) {
            String sha = now.get(e.getKey());
            if (sha == null) {
                out.add("missing since gated: " + e.getKey());
            } else if (!sha.equals(e.getValue())) {
                out.add("changed since gated: " + e.getKey());
            }
        }
        for (String f : now.keySet()) {
            if (!recorded.containsKey(f)) {
                out.add("new in scope since gated: " + f);
            }
        }
        return out;
    }
}
