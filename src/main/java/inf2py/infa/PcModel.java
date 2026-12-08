package inf2py.infa;

import inf2py.core.Kb;
import java.util.Map;

/** Everything done after the files are read: links between objects, parameters, the shared layer. */
public final class PcModel {

    private PcModel() {
    }

    public static boolean isParameterFile(String lowerPath) {
        return ParameterFiles.isParameterFile(lowerPath);
    }

    public static void readParameterFile(Kb kb, String path, byte[] bytes, Map<String, Integer> found,
            Map<String, Integer> written) {
        ParameterFiles.read(kb, path, bytes, found, written);
    }

    public static void finish(Kb kb) {
        Shortcuts.resolve(kb);
        Instances.resolve(kb);
        Workflows.resolve(kb);
        SqlItems.build(kb);
        SharedLayer.build(kb);
    }
}
