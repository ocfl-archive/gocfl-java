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
package org.objectspace.gocfl.ocfl.object;

/**
 * Enumeration of statistical information categories that can be included in OCFL object and storage root reports.
 */
public enum StatInfo {

    /**
     * Count and listing of object folders.
     */
    OBJECT_FOLDERS("ObjectFolders"),

    /**
     * Extension information.
     */
    EXTENSION("Extension"),

    /**
     * Extension configuration information.
     */
    EXTENSION_CONFIGS("ExtensionConfigs"),

    /**
     * Count of objects in the storage root.
     */
    OBJECTS("Objects"),

    /**
     * Object version history and metadata.
     */
    OBJECT_VERSIONS("ObjectVersions"),

    /**
     * State of object versions (logical file states).
     */
    OBJECT_VERSION_STATE("ObjectVersionState"),

    /**
     * Object manifest information (physical file mapping).
     */
    OBJECT_MANIFEST("ObjectManifest"),

    /**
     * Object extension information.
     */
    OBJECT_EXTENSION("ObjectExtension"),

    /**
     * Object extension configuration details.
     */
    OBJECT_EXTENSION_CONFIGS("ObjectExtensionConfigs");

    private final String key;

    StatInfo(String key) {
        this.key = key;
    }

    /**
     * Returns the string key representation of the stat category.
     *
     * @return string key
     */
    public String getKey() {
        return key;
    }

    /**
     * Parses a string key into a corresponding {@link StatInfo} instance.
     *
     * @param key string key
     * @return StatInfo constant or {@code null} if unknown
     */
    public static StatInfo fromKey(String key) {
        if (key == null) {
            return null;
        }
        for (StatInfo s : values()) {
            if (s.key.equalsIgnoreCase(key.trim()) || s.name().equalsIgnoreCase(key.trim())) {
                return s;
            }
        }
        return null;
    }
}
