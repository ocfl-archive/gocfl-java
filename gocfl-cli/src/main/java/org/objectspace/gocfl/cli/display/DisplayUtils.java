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
package org.objectspace.gocfl.cli.display;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Utility helper methods for Display templates and HTTP handling.
 */
public final class DisplayUtils {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private DisplayUtils() {}

    /**
     * URL-encodes a path or ID component while preserving forward slashes.
     *
     * @param input raw string
     * @return encoded string
     */
    public static String pathEscape(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return URLEncoder.encode(input, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("%2F", "/");
    }

    /**
     * Formats a byte size into a human-readable string (e.g. 1.2 MB).
     *
     * @param bytes byte count
     * @return formatted size string
     */
    public static String formatBytes(long bytes) {
        if (bytes <= 0) {
            return "0 B";
        }
        String[] units = {"B", "KB", "MB", "GB", "TB", "PB"};
        int unitIndex = (int) (Math.log10(bytes) / Math.log10(1024));
        if (unitIndex >= units.length) {
            unitIndex = units.length - 1;
        }
        double value = bytes / Math.pow(1024, unitIndex);
        if (unitIndex == 0) {
            return String.format("%d %s", bytes, units[unitIndex]);
        }
        return String.format("%.2f %s", value, units[unitIndex]);
    }

    /**
     * Calculates the relative path from a detail page to the object root URL.
     *
     * @param fileName file path
     * @return relative path string (e.g. "../../../")
     */
    public static String getRelativePathToObject(String fileName) {
        int segments = 2; // "detail" and checksum
        if (fileName != null && !fileName.isEmpty()) {
            String[] parts = fileName.replace('\\', '/').split("/");
            segments += parts.length;
        }
        return "../".repeat(segments);
    }

    /**
     * Calculates the relative path from a detail page to the storage root URL.
     *
     * @param fileName file path
     * @return relative path string (e.g. "../../../../../")
     */
    public static String getRelativePathToRoot(String fileName) {
        int segments = 4; // "object", "id", "{id}", "detail", checksum
        if (fileName != null && !fileName.isEmpty()) {
            String[] parts = fileName.replace('\\', '/').split("/");
            segments += parts.length;
        }
        return "../".repeat(segments);
    }

    /**
     * Formats an object as indented JSON.
     *
     * @param object object to serialize
     * @return JSON string or empty string on error
     */
    public static String toJson(Object object) {
        if (object == null) {
            return "";
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            return String.valueOf(object);
        }
    }
}
