package inf2py.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Parses a command's arguments: positional values and {@code --name value} options from a known set. */
public final class Options {

    public final List<String> positional = new ArrayList<>();
    private final Map<String, String> values = new LinkedHashMap<>();

    public Options(List<String> args, Set<String> known) throws UsageException {
        for (int i = 0; i < args.size(); i++) {
            String arg = args.get(i);
            if (arg.startsWith("--")) {
                String name = arg.substring(2);
                if (!known.contains(name)) {
                    throw new UsageException("unknown option " + arg);
                }
                if (i + 1 >= args.size()) {
                    throw new UsageException("option " + arg + " needs a value");
                }
                if (values.containsKey(name)) {
                    throw new UsageException("option " + arg + " given twice");
                }
                values.put(name, args.get(++i));
            } else {
                positional.add(arg);
            }
        }
    }

    public String get(String name, String fallback) {
        return values.getOrDefault(name, fallback);
    }

    public boolean has(String name) {
        return values.containsKey(name);
    }
}
