/*
 * Copyright 2026 University Library Basel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.objectspace.gocfl.examples.common;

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
