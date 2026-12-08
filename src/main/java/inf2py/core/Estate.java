package inf2py.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** An estate folder handed over as files (AD-5): its name and its files, in a fixed order. */
public final class Estate {

    public final Path folder;
    public final String name;

    private Estate(Path folder, String name) {
        this.folder = folder;
        this.name = name;
    }

    /** Group and estate names are lower-case letters, digits and hyphens (conventions). */
    public static Estate open(Path folder) throws UsageException {
        if (!Files.isDirectory(folder)) {
            throw new UsageException("estate folder not found: " + folder);
        }
        Path abs = folder.toAbsolutePath().normalize();
        String name = abs.getFileName() == null ? "" : abs.getFileName().toString();
        if (!name.matches("[a-z0-9][a-z0-9-]*")) {
            throw new UsageException("estate folder name '" + name + "' must be lower-case letters, digits and hyphens");
        }
        return new Estate(abs, name);
    }

    /** Every file under the estate, as paths relative to it with '/' separators, sorted by code point. */
    public List<String> files() throws IOException {
        try (Stream<Path> walk = Files.walk(folder)) {
            return walk.filter(Files::isRegularFile).map(p -> folder.relativize(p).toString().replace('\\', '/'))
                    .sorted(Text::compare).collect(Collectors.toList());
        }
    }

    public byte[] bytes(String relative) throws IOException {
        return Files.readAllBytes(folder.resolve(relative));
    }

    public static String sha256(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
