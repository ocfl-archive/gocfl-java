package org.gocfl.examples.common;

import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight helper to parse command-line arguments formatted as {@code -flag value} or {@code --flag=value}.
 */
public final class CliArgs {

    private final Map<String, String> flags = new HashMap<>();

    private CliArgs(String[] args) {
        if (args == null) {
            return;
        }
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--") && arg.contains("=")) {
                int eq = arg.indexOf('=');
                String key = arg.substring(2, eq).trim().toLowerCase();
                String val = arg.substring(eq + 1).trim();
                flags.put(key, val);
            } else if (arg.startsWith("-")) {
                String key = arg.replaceFirst("^-+", "").trim().toLowerCase();
                if (i + 1 < args.length && !args[i + 1].startsWith("-")) {
                    flags.put(key, args[++i].trim());
                } else {
                    flags.put(key, "true");
                }
            }
        }
    }

    public static CliArgs parse(String[] args) {
        return new CliArgs(args);
    }

    public String get(String key) {
        return flags.get(key.toLowerCase());
    }

    public String getOrDefault(String key, String defaultValue) {
        return flags.getOrDefault(key.toLowerCase(), defaultValue);
    }

    public boolean has(String key) {
        return flags.containsKey(key.toLowerCase());
    }
}
