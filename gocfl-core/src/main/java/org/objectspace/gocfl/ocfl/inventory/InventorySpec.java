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
package org.objectspace.gocfl.ocfl.inventory;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.util.Objects;

/**
 * Enumeration representing the formal OCFL inventory specification URL identifier (the {@code "type"} field in {@code inventory.json}).
 * <p>
 * Supported specification types:
 * <ul>
 *   <li>{@link #SPEC_1_0}: {@code "https://ocfl.io/1.0/spec/#inventory"} (OCFL 1.0)</li>
 *   <li>{@link #SPEC_1_1}: {@code "https://ocfl.io/1.1/spec/#inventory"} (OCFL 1.1 - default)</li>
 *   <li>{@link #SPEC_2_0}: {@code "https://ocfl.io/2.0/spec/#inventory"} (OCFL 2.0 draft)</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#inventory">OCFL 1.1 Inventory Specification</a>
 * @see OcflVersion
 */
public enum InventorySpec {

    /**
     * OCFL 1.0 Inventory Specification URL ({@code "https://ocfl.io/1.0/spec/#inventory"}).
     */
    SPEC_1_0("https://ocfl.io/1.0/spec/#inventory", OcflVersion.V1_0),

    /**
     * OCFL 1.1 Inventory Specification URL ({@code "https://ocfl.io/1.1/spec/#inventory"}).
     */
    SPEC_1_1("https://ocfl.io/1.1/spec/#inventory", OcflVersion.V1_1),

    /**
     * OCFL 2.0 Inventory Specification URL ({@code "https://ocfl.io/2.0/spec/#inventory"}).
     */
    SPEC_2_0("https://ocfl.io/2.0/spec/#inventory", OcflVersion.V2_0);

    private final String url;
    private final OcflVersion ocflVersion;

    InventorySpec(String url, OcflVersion ocflVersion) {
        this.url = url;
        this.ocflVersion = ocflVersion;
    }

    /**
     * Returns the full specification type URL string (e.g. {@code "https://ocfl.io/1.1/spec/#inventory"}).
     *
     * @return specification type URL
     */
    @JsonValue
    public String getUrl() {
        return url;
    }

    /**
     * Returns the associated {@link OcflVersion}.
     *
     * @return the OCFL version
     */
    public OcflVersion getVersion() {
        return ocflVersion;
    }

    /**
     * Returns the appropriate {@link InventorySpec} for the given {@link OcflVersion}.
     *
     * @param version OCFL version
     * @return matching inventory specification enum
     */
    public static InventorySpec fromVersion(OcflVersion version) {
        Objects.requireNonNull(version, "version must not be null");
        return switch (version) {
            case V1_0 -> SPEC_1_0;
            case V1_1 -> SPEC_1_1;
            case V2_0 -> SPEC_2_0;
        };
    }

    /**
     * Resolves an {@link InventorySpec} from its URL string.
     *
     * @param url specification type URL string
     * @return matching {@link InventorySpec}
     * @throws IllegalArgumentException if URL is null, blank, or unsupported
     */
    @JsonCreator
    public static InventorySpec fromUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("Inventory spec URL must not be null or blank");
        }
        String trimmed = url.trim();
        for (InventorySpec spec : values()) {
            if (spec.url.equalsIgnoreCase(trimmed)) {
                return spec;
            }
        }
        throw new IllegalArgumentException("Unsupported inventory specification URL: " + url);
    }

    @Override
    public String toString() {
        return url;
    }
}
