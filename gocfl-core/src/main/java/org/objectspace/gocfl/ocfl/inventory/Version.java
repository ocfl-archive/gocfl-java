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

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionV11;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.IOException;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Contract for a single OCFL object version entry.
 * <p>
 * Each version entry in {@code inventory.json} encapsulates:
 * <ul>
 *   <li>{@code created}: RFC 3339 formatted creation timestamp (with timezone offset)</li>
 *   <li>{@code message}: Commit or change description</li>
 *   <li>{@code user}: Author name and address (URI or mailto)</li>
 *   <li>{@code state}: Logical directory snapshot mapping digests to logical file paths</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#version">OCFL 1.1 Version Block</a>
 * @see Versions
 * @see State
 * @see User
 */
@JsonDeserialize(as = VersionV11.class)
public interface Version extends Serializable {

    /**
     * Returns the timestamp when this version was created.
     *
     * @return creation timestamp as {@link OffsetDateTime}
     */
    OffsetDateTime getCreated();

    /**
     * Sets the version creation timestamp.
     *
     * @param created creation timestamp
     */
    void setCreated(OffsetDateTime created);

    /**
     * Fluent setter for the creation timestamp.
     *
     * @param created creation timestamp
     * @return this version instance for method chaining
     */
    Version withCreated(OffsetDateTime created);

    /**
     * Returns the commit or change message for this version.
     *
     * @return commit message
     */
    String getMessage();

    /**
     * Sets the commit message.
     *
     * @param message commit message
     */
    void setMessage(String message);

    /**
     * Fluent setter for the commit message.
     *
     * @param message commit message
     * @return this version instance for method chaining
     */
    Version withMessage(String message);

    /**
     * Returns the author/committer user metadata.
     *
     * @return user metadata
     */
    User getUser();

    /**
     * Sets the author user metadata.
     *
     * @param user user metadata
     */
    void setUser(User user);

    /**
     * Fluent setter for the author user metadata.
     *
     * @param user user metadata
     * @return this version instance for method chaining
     */
    Version withUser(User user);

    /**
     * Fluent setter creating and setting author user metadata.
     *
     * @param name author name
     * @param address author address (e.g. {@code "mailto:user@example.org"})
     * @return this version instance for method chaining
     */
    Version withUser(String name, String address);

    /**
     * Returns the logical file state snapshot for this version.
     *
     * @return version state mapping digests to logical paths
     */
    State getState();

    /**
     * Sets the logical file state snapshot.
     *
     * @param state logical state
     */
    void setState(State state);

    /**
     * Fluent setter for the logical file state snapshot.
     *
     * @param state logical state
     * @return this version instance for method chaining
     */
    Version withState(State state);

    /**
     * Returns the version number associated with this version entry (e.g. {@code "v1"}).
     *
     * @return version number
     */
    VersionNumber getVersionNumber();

    /**
     * Sets the version number for this entry.
     *
     * @param versionNumber version number
     */
    void setVersionNumber(VersionNumber versionNumber);

    /**
     * Fluent setter for the version number.
     *
     * @param versionNumber version number
     * @return this version instance for method chaining
     */
    Version withVersionNumber(VersionNumber versionNumber);

    /**
     * Checks if a logical file path exists in this version's state.
     *
     * @param stateFilename logical file path
     * @return {@code true} if present, {@code false} otherwise
     */
    boolean hasFile(String stateFilename);

    /**
     * Returns the content digest for a logical file path in this version's state.
     *
     * @param stateFilename logical file path
     * @return content digest string, or {@code null} if not found
     */
    String getDigest(String stateFilename);

    /**
     * Adds or updates a file mapping in this version's state.
     *
     * @param stateFilename logical file path
     * @param digest content digest
     * @return {@code true} if added or modified
     */
    boolean addFile(String stateFilename, String digest);

    /**
     * Removes a file from this version's logical state.
     *
     * @param stateFilename logical file path
     * @return {@code true} if found and removed
     */
    boolean deleteFile(String stateFilename);

    /**
     * Renames a logical file in this version's state.
     *
     * @param oldFilename current logical path
     * @param newFilename target logical path
     * @return {@code true} if renamed
     */
    boolean renameFile(String oldFilename, String newFilename);

    /**
     * Copies a logical file in this version's state.
     *
     * @param srcFilename source logical path
     * @param dstFilename destination logical path
     * @return {@code true} if copied
     */
    boolean copyFile(String srcFilename, String dstFilename);

    /**
     * Finds the content digest for a file as an {@link Optional}.
     *
     * @param stateFilename logical file path
     * @return optional digest string
     */
    Optional<String> findDigest(String stateFilename);

    /**
     * Validates this version entry (timestamp presence, user metadata, state paths).
     *
     * @param versionNumber version number for context
     * @param status validation status collector
     */
    void validate(VersionNumber versionNumber, ValidationStatus status);

    /**
     * Obfuscates author information and commit messages.
     *
     * @param obfuscatable obfuscator
     */
    void obfuscate(Obfuscatable obfuscatable);

    /**
     * Creates a new empty default version.
     *
     * @return a new version
     */
    static Version create() {
        return new VersionV11();
    }

    /**
     * Creates a new version initialized with the given version number.
     *
     * @param versionNumber version number
     * @return a new version
     */
    static Version create(VersionNumber versionNumber) {
        return new VersionV11(versionNumber);
    }

    /**
     * Jackson JSON serializer for {@link OffsetDateTime} formatting timestamps to ISO-8601/RFC 3339.
     */
    class OffsetDateTimeSerializer extends JsonSerializer<OffsetDateTime> {
        @Override
        public void serialize(OffsetDateTime value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else {
                gen.writeString(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(value.truncatedTo(ChronoUnit.SECONDS)));
            }
        }
    }

    /**
     * Jackson JSON deserializer for {@link OffsetDateTime} parsing RFC 3339 timestamps.
     */
    class OffsetDateTimeDeserializer extends JsonDeserializer<OffsetDateTime> {
        @Override
        public OffsetDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String text = p.getText();
            if (text == null || text.isBlank()) {
                return null;
            }
            try {
                return OffsetDateTime.parse(text.trim()).truncatedTo(ChronoUnit.SECONDS);
            } catch (Exception e) {
                return null;
            }
        }
    }
}
