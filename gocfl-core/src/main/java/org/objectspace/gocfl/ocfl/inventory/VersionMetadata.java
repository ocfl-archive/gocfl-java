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

import java.io.Serial;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Contains flattened metadata for a specific OCFL version snapshot (timestamp, message, author name and address).
 */
public class VersionMetadata implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private OffsetDateTime created;
    private String message;
    private String name;
    private String address;

    /**
     * Constructs a new VersionMetadata with current UTC timestamp and empty fields.
     */
    public VersionMetadata() {
        this.created = OffsetDateTime.now(ZoneOffset.UTC);
        this.message = "";
        this.name = "";
        this.address = "";
    }

    /**
     * Constructs a new VersionMetadata with the specified attributes.
     *
     * @param created creation timestamp
     * @param message commit or change message
     * @param name author name
     * @param address author address (e.g. {@code "mailto:user@example.org"})
     */
    public VersionMetadata(OffsetDateTime created, String message, String name, String address) {
        this.created = created;
        this.message = message != null ? message : "";
        this.name = name != null ? name : "";
        this.address = address != null ? address : "";
    }

    /**
     * Returns the version creation timestamp.
     *
     * @return creation timestamp
     */
    public OffsetDateTime getCreated() {
        return created;
    }

    /**
     * Sets the version creation timestamp.
     *
     * @param created creation timestamp
     */
    public void setCreated(OffsetDateTime created) {
        this.created = created;
    }

    /**
     * Returns the version commit or change message.
     *
     * @return commit message
     */
    public String getMessage() {
        return message;
    }

    /**
     * Sets the version commit or change message.
     *
     * @param message commit message
     */
    public void setMessage(String message) {
        this.message = message != null ? message : "";
    }

    /**
     * Returns the author or committer name.
     *
     * @return author name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the author or committer name.
     *
     * @param name author name
     */
    public void setName(String name) {
        this.name = name != null ? name : "";
    }

    /**
     * Returns the author address (mailto URI or identifier).
     *
     * @return author address string
     */
    public String getAddress() {
        return address;
    }

    /**
     * Sets the author address.
     *
     * @param address author address string
     */
    public void setAddress(String address) {
        this.address = address != null ? address : "";
    }
}
