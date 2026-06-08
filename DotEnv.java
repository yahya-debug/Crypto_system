package project1;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DotEnv {
    private static final Map<String, String> cache = new HashMap<>();
    private static boolean loaded = false;

    public static String get(String key) {
        if (!loaded) load();
        String val = cache.get(key);
        if (val == null) val = System.getenv(key);
        return val;
    }

    public static String getOrThrow(String key) {
        String val = get(key);
        if (val == null || val.isBlank())
            throw new IllegalStateException("Missing " + key + " in .env or environment");
        return val;
    }

    private static void load() {
        try {
            List<String> lines = Files.readAllLines(Paths.get(".env"));
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq == -1) continue;
                String k = line.substring(0, eq).trim();
                String v = line.substring(eq + 1).trim();
                if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'")))
                    v = v.substring(1, v.length() - 1);
                cache.put(k, v);
            }
        } catch (IOException e) {
            // .env file not found — fall back to System.getenv
        }
        loaded = true;
    }
}
