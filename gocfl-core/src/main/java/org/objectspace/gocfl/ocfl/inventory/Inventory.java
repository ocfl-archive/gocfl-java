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

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.objectspace.gocfl.ocfl.inventory.impl.DefaultInventoryFactory;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.InventoryV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.InventoryV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.InventoryV20;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.InputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Root contract for an OCFL Object Inventory document ({@code inventory.json}).
 * <p>
 * An OCFL Inventory is the central metadata document stored in the root of an OCFL Object
 * and in each version directory. It records the object's unique identifier, specification version,
 * primary cryptographic digest algorithm, the head version pointer, physical-to-digest storage
 * manifest, logical version states, and optional fixity blocks.
 * <p>
 * This interface supports polymorphic JSON serialization and deserialization across multiple
 * OCFL specifications (OCFL 1.0, 1.1, and 2.0) via Jackson's {@link JsonTypeInfo}.
 *
 * @see <a href="https://ocfl.io/1.1/spec/#inventory">OCFL 1.1 Inventory Specification</a>
 * @see Manifest
 * @see Versions
 * @see Fixity
 */
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible = true,
        defaultImpl = InventoryV11.class
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = InventoryV10.class, name = "https://ocfl.io/1.0/spec/#inventory"),
        @JsonSubTypes.Type(value = InventoryV11.class, name = "https://ocfl.io/1.1/spec/#inventory"),
        @JsonSubTypes.Type(value = InventoryV20.class, name = "https://ocfl.io/2.0/spec/#inventory")
})
public interface Inventory extends Serializable {

    /**
     * Standard filename for the inventory document as defined by the OCFL specification.
     */
    String INVENTORY_FILENAME = "inventory.json";

    /**
     * Preconfigured Jackson {@link ObjectMapper} for reading and formatting inventory JSON documents.
     */
    ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    /**
     * Returns the unique OCFL Object identifier (e.g. a URI, URN, or unique string).
     *
     * @return the unique object identifier
     */
    String getId();

    /**
     * Sets the unique OCFL Object identifier.
     *
     * @param id the unique object identifier
     */
    void setId(String id);

    /**
     * Fluent setter for the object identifier.
     *
     * @param id the unique object identifier
     * @return this inventory instance for method chaining
     */
    Inventory withId(String id);

    /**
     * Returns the raw specification type URI (e.g. {@code "https://ocfl.io/1.1/spec/#inventory"}).
     *
     * @return the specification type URI string
     */
    String getType();

    /**
     * Sets the raw specification type URI.
     *
     * @param type the specification type URI string
     */
    void setType(String type);

    /**
     * Returns the resolved {@link InventorySpec} enum representing the specification version.
     *
     * @return the resolved inventory specification
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    InventorySpec getSpec();

    /**
     * Returns the associated {@link OcflVersion} corresponding to this inventory document.
     *
     * @return the OCFL specification version
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    OcflVersion getVersion();

    /**
     * Returns the primary cryptographic digest algorithm used for the manifest and state mappings.
     *
     * @return the primary digest algorithm (e.g. SHA-512)
     */
    DigestAlgorithm getDigestAlgorithm();

    /**
     * Sets the primary digest algorithm.
     *
     * @param digestAlgorithm the primary digest algorithm
     */
    void setDigestAlgorithm(DigestAlgorithm digestAlgorithm);

    /**
     * Fluent setter for the primary digest algorithm.
     *
     * @param digestAlgorithm the primary digest algorithm
     * @return this inventory instance for method chaining
     */
    Inventory withDigestAlgorithm(DigestAlgorithm digestAlgorithm);

    /**
     * Returns the head version number pointer (e.g. {@code "v1"}, {@code "v0002"}).
     *
     * @return the head version number
     */
    VersionNumber getHead();

    /**
     * Sets the head version number pointer.
     *
     * @param head the head version number
     */
    void setHead(VersionNumber head);

    /**
     * Fluent setter for the head version pointer.
     *
     * @param head the head version number
     * @return this inventory instance for method chaining
     */
    Inventory withHead(VersionNumber head);

    /**
     * Returns the configured content directory name (default is {@code "content"}).
     *
     * @return the content directory name, or {@code null} if default
     */
    String getContentDirectory();

    /**
     * Sets the content directory name.
     *
     * @param contentDirectory custom content directory name
     */
    void setContentDirectory(String contentDirectory);

    /**
     * Fluent setter for the content directory name.
     *
     * @param contentDir custom content directory name
     * @return this inventory instance for method chaining
     */
    default Inventory withContentDir(String contentDir) {
        return withContentDirectory(contentDir);
    }

    /**
     * Fluent setter for the content directory name.
     *
     * @param contentDirectory custom content directory name
     * @return this inventory instance for method chaining
     */
    Inventory withContentDirectory(String contentDirectory);

    /**
     * Returns the effective content directory path (defaults to {@code "content"} if not explicitly configured).
     *
     * @return the effective content directory name
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    default String getRealContentDir() {
        String dir = getContentDirectory();
        return (dir != null && !dir.isBlank()) ? dir : "content";
    }

    /**
     * Returns the physical file manifest mapping content digests to physical storage paths.
     *
     * @return the manifest
     */
    Manifest getManifest();

    /**
     * Sets the physical file manifest.
     *
     * @param manifest the manifest to set
     */
    void setManifest(Manifest manifest);

    /**
     * Fluent setter for the manifest.
     *
     * @param manifest the manifest to set
     * @return this inventory instance for method chaining
     */
    Inventory withManifest(Manifest manifest);

    /**
     * Returns the version history mapping containing all version snapshots.
     *
     * @return the versions collection
     */
    Versions getVersions();

    /**
     * Sets the version history mapping.
     *
     * @param versions the versions collection
     */
    void setVersions(Versions versions);

    /**
     * Fluent setter for the versions mapping.
     *
     * @param versions the versions collection
     * @return this inventory instance for method chaining
     */
    Inventory withVersions(Versions versions);

    /**
     * Returns the fixity block with auxiliary checksums, or an empty fixity block.
     *
     * @return the fixity block
     */
    Fixity getFixity();

    /**
     * Sets the fixity block with auxiliary checksums.
     *
     * @param fixity the fixity block to set
     */
    void setFixity(Fixity fixity);

    /**
     * Fluent setter for the fixity block.
     *
     * @param fixity the fixity block to set
     * @return this inventory instance for method chaining
     */
    Inventory withFixity(Fixity fixity);

    /**
     * Checks if version numbers in this inventory use zero-padding (e.g. {@code "v0001"}).
     *
     * @return {@code true} if versions are zero-padded, {@code false} otherwise
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    boolean isPadded();

    /**
     * Returns the padding length of version numbers if padded, or {@code -1} for unpadded versions.
     *
     * @return padding length or {@code -1}
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    int getPadding();

    /**
     * Creates and appends a new version to the object history, cloning the previous version's state
     * and advancing the head pointer.
     *
     * @param message commit or change description
     * @param userName author or committer name
     * @param userAddress author or committer email or URI
     * @return the newly created version
     */
    Version newVersion(String message, String userName, String userAddress);

    /**
     * Creates and appends a new version with the given message and blank author metadata.
     *
     * @param message commit or change description
     * @return the newly created version
     */
    default Version newVersion(String message) {
        return newVersion(message, "", "");
    }

    /**
     * Creates and appends a new version with default message "Initial commit".
     *
     * @return the newly created version
     */
    default Version newVersion() {
        return newVersion("Initial commit", "", "");
    }

    /**
     * Adds a physical file mapping and records it in the latest version's logical state.
     *
     * @param logicalPath logical path of the file in the version state
     * @param physicalPath physical relative path in the object directory structure
     * @param digest primary content digest
     * @param fixityDigests optional map of auxiliary algorithm digests for the fixity block
     * @return {@code true} if the file was added or state modified
     */
    boolean addFile(String logicalPath, String physicalPath, String digest, Map<DigestAlgorithm, String> fixityDigests);

    /**
     * Adds a physical file mapping without additional fixity checksums.
     *
     * @param logicalPath logical path in version state
     * @param physicalPath physical storage path
     * @param digest primary content digest
     * @return {@code true} if added or modified
     */
    default boolean addFile(String logicalPath, String physicalPath, String digest) {
        return addFile(logicalPath, physicalPath, digest, null);
    }

    /**
     * Adds multiple logical files pointing to the same physical file and checksums.
     *
     * @param stateFilenames list of logical paths in version state
     * @param manifestFilename physical storage path
     * @param checksums map of algorithm to digest string
     */
    default void addFile(java.util.List<String> stateFilenames, String manifestFilename, Map<DigestAlgorithm, String> checksums) {
        if (stateFilenames == null || manifestFilename == null || checksums == null || checksums.isEmpty()) {
            return;
        }
        String primaryDigest = checksums.get(getDigestAlgorithm());
        if (primaryDigest == null) {
            primaryDigest = checksums.values().iterator().next();
        }
        for (String stateFilename : stateFilenames) {
            addFile(stateFilename, manifestFilename, primaryDigest, checksums);
        }
    }

    /**
     * Constructs the standard physical manifest path for a file in the head version content directory.
     *
     * @param stateFilename logical file path
     * @return formatted physical path (e.g. {@code "v1/content/sub/file.txt"})
     */
    default String buildManifestName(String stateFilename) {
        return buildManifestNameVersion(stateFilename, getHead());
    }

    /**
     * Constructs the standard physical manifest path for a file in a specific version's content directory.
     *
     * @param stateFilename logical file path
     * @param versionNumber version number
     * @return formatted physical path (e.g. {@code "v2/content/sub/file.txt"})
     */
    default String buildManifestNameVersion(String stateFilename, VersionNumber versionNumber) {
        VersionNumber vn = versionNumber != null ? versionNumber : getHead();
        String p = stateFilename.replace('\\', '/').trim();
        while (p.startsWith("/")) p = p.substring(1);
        return vn.text() + "/" + getRealContentDir() + "/" + p;
    }

    /**
     * Calculates the digest of the serialized inventory JSON using the primary digest algorithm.
     *
     * @return lowercase hex-encoded digest string
     */
    default String calculateInventoryDigest() {
        try {
            return calculateSidecarDigest(getDigestAlgorithm());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Calculates the digest of the serialized inventory JSON using the specified algorithm.
     *
     * @param algorithm digest algorithm to compute
     * @return lowercase hex-encoded digest string
     */
    default String calculateInventoryDigest(DigestAlgorithm algorithm) {
        try {
            return calculateSidecarDigest(algorithm);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Iterates over all files in a specific version's logical state, resolving physical paths from the manifest.
     *
     * @param versionNumber target version number
     * @param callback callback invoked for each file entry
     * @throws Exception if an error occurs during iteration
     */
    default void iterateFiles(VersionNumber versionNumber, StateFileCallback callback) throws Exception {
        if (callback == null || getVersions() == null) {
            return;
        }
        Version v = getVersions().getVersion(versionNumber);
        if (v == null || v.getState() == null) {
            return;
        }
        for (Map.Entry<String, java.util.List<String>> entry : v.getState().getMap().entrySet()) {
            String digest = entry.getKey();
            java.util.List<String> logicalFiles = entry.getValue();
            java.util.List<String> physFiles = getManifest() != null ? getManifest().getFiles(digest) : java.util.Collections.emptyList();
            callback.onFile(physFiles, logicalFiles, digest);
        }
    }

    /**
     * Deletes a logical file from the latest version's state.
     *
     * @param logicalPath logical file path to remove
     * @return {@code true} if the file was found and removed
     */
    boolean deleteFile(String logicalPath);

    /**
     * Renames or moves a logical file in the latest version's state without altering its digest.
     *
     * @param oldLogicalPath current logical path
     * @param newLogicalPath target logical path
     * @return {@code true} if the file was renamed
     */
    boolean renameFile(String oldLogicalPath, String newLogicalPath);

    /**
     * Copies a logical file to a new path in the latest version's state without duplicating physical storage.
     *
     * @param srcLogicalPath source logical path
     * @param dstLogicalPath destination logical path
     * @return {@code true} if the file was copied
     */
    boolean copyFile(String srcLogicalPath, String dstLogicalPath);

    /**
     * Iterates over all logical and physical files in the latest version of the inventory.
     *
     * @param callback callback invoked for each file
     * @throws Exception if iteration fails
     */
    void iterateStateFiles(StateFileCallback callback) throws Exception;

    /**
     * Serializes this inventory to a formatted JSON string.
     *
     * @return formatted JSON string
     * @throws RuntimeException if serialization fails
     */
    default String asJson() {
        try {
            return OBJECT_MAPPER.writeValueAsString(this);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize inventory to JSON: " + e.getMessage(), e);
        }
    }

    /**
     * Serializes this inventory to a JSON UTF-8 byte array.
     *
     * @return serialized JSON bytes
     * @throws RuntimeException if serialization fails
     */
    default byte[] bytes() {
        try {
            return OBJECT_MAPPER.writeValueAsBytes(this);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize inventory to JSON bytes: " + e.getMessage(), e);
        }
    }

    /**
     * Returns the expected sidecar filename for a specific digest algorithm (e.g. {@code "inventory.json.sha512"}).
     *
     * @param algorithm digest algorithm
     * @return sidecar filename string
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    default String getSidecarFilename(DigestAlgorithm algorithm) {
        DigestAlgorithm alg = algorithm != null ? algorithm : getDigestAlgorithm();
        return INVENTORY_FILENAME + "." + alg.getIdentifier();
    }

    /**
     * Returns the expected sidecar filename using the inventory's primary digest algorithm.
     *
     * @return sidecar filename string
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    default String getSidecarFilename() {
        return getSidecarFilename(getDigestAlgorithm());
    }

    /**
     * Calculates the digest string for the sidecar file of this serialized inventory.
     *
     * @param algorithm digest algorithm
     * @return lowercase hex-encoded checksum
     * @throws Exception if serialization or checksum computation fails
     */
    String calculateSidecarDigest(DigestAlgorithm algorithm) throws Exception;

    /**
     * Calculates the digest string for the sidecar file using the primary digest algorithm.
     *
     * @return lowercase hex-encoded checksum
     * @throws Exception if computation fails
     */
    String calculateSidecarDigest() throws Exception;

    /**
     * Writes the inventory sidecar file ({@code inventory.json.<alg>}) to the specified directory.
     *
     * @param targetDirectory directory where the sidecar file will be created
     * @param algorithm digest algorithm
     * @throws Exception if writing fails
     */
    void writeSidecar(Path targetDirectory, DigestAlgorithm algorithm) throws Exception;

    /**
     * Writes the inventory sidecar file using the primary digest algorithm to the specified directory.
     *
     * @param targetDirectory directory where the sidecar file will be created
     * @throws Exception if writing fails
     */
    void writeSidecar(Path targetDirectory) throws Exception;

    /**
     * Writes both inventory.json and its sidecar file into the given virtual filesystem.
     *
     * @param fsys target virtual filesystem
     * @throws Exception if writing fails
     */
    default void write(org.objectspace.filesystem.WritableFileSystem fsys) throws Exception {
        if (fsys != null) {
            org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils.writeString(fsys, "inventory.json", asJson());
            writeSidecar(fsys);
        }
    }

    /**
     * Writes the inventory sidecar file into the given virtual filesystem.
     *
     * @param fsys target virtual filesystem
     * @throws Exception if writing fails
     */
    default void writeSidecar(org.objectspace.filesystem.WritableFileSystem fsys) throws Exception {
        if (fsys != null) {
            DigestAlgorithm alg = getDigestAlgorithm();
            String digest = calculateSidecarDigest(alg);
            String sidecarFilename = "inventory.json." + (alg != null ? alg.getIdentifier() : "sha512");
            org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils.writeString(fsys, sidecarFilename, digest + "\tinventory.json\n");
        }
    }

    /**
     * Performs comprehensive validation of this inventory document against the OCFL specification rules.
     *
     * @param status validation status collector to append errors and warnings to
     */
    void validate(ValidationStatus status);

    /**
     * Performs comprehensive validation of this inventory document and records results in the logger's validation status.
     *
     * @param logger OCFL logger to record validation issues
     */
    default void validate(OcflLogger logger) {
        if (logger != null) {
            validate(logger.getValidationStatus());
        }
    }

    /**
     * Performs validation of this inventory and returns a new {@link ValidationStatus}.
     *
     * @return validation status with recorded errors and warnings
     */
    default ValidationStatus validate() {
        ValidationStatus status = new ValidationStatus();
        validate(status);
        return status;
    }

    /**
     * Extracts a flat, easily inspectable {@link Metadata} representation of this inventory.
     *
     * @return metadata object
     */
    Metadata extractMetadata();

    /**
     * Obfuscates sensitive identifiers, paths, and user metadata for privacy preservation or test data generation.
     *
     * @param obfuscatable obfuscation strategy or callback
     */
    void obfuscate(Obfuscatable obfuscatable);

    // =========================================================================
    // Static Factory & Parsing Methods
    // =========================================================================

    /**
     * Checks if this inventory has been modified in-memory.
     *
     * @return {@code true} if modified
     */
    @com.fasterxml.jackson.annotation.JsonIgnore
    default boolean isModified() {
        return false;
    }

    /**
     * Sets the modified status flag of this inventory.
     *
     * @param modified modified flag
     */
    default void setModified(boolean modified) {
    }

    /**
     * Marks this inventory as modified.
     */
    default void setModified() {
        setModified(true);
    }

    /**
     * Serializes this inventory to a formatted JSON string.
     *
     * @return JSON string
     */
    default String serialize() {
        return asJson();
    }

    /**
     * Deserializes an inventory document from a JSON string.
     *
     * @param json JSON string
     * @return parsed Inventory instance
     */
    static Inventory deserialize(String json) {
        return fromJson(json);
    }

    /**
     * Creates a new empty inventory for the given object ID and OCFL specification version.
     *
     * @param id object identifier
     * @param version OCFL version
     * @return a new inventory instance
     */
    static Inventory create(String id, OcflVersion version) {
        return create(id, version, DigestAlgorithm.SHA512);
    }

    /**
     * Creates a new empty inventory for the given object ID and OCFL version.
     *
     * @param id object identifier
     * @param version OCFL specification version
     * @param digestAlgorithm primary digest algorithm
     * @return a new inventory instance
     */
    static Inventory create(String id, OcflVersion version, DigestAlgorithm digestAlgorithm) {
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        return switch (version) {
            case V1_0 -> new InventoryV10(id, digestAlgorithm);
            case V1_1 -> new InventoryV11(id, digestAlgorithm);
            case V2_0 -> new InventoryV20(id, digestAlgorithm);
        };
    }

    /**
     * Creates a new empty inventory for the given object ID and inventory specification.
     *
     * @param id object identifier
     * @param spec inventory specification
     * @param digestAlgorithm primary digest algorithm
     * @return a new inventory instance
     */
    static Inventory create(String id, InventorySpec spec, DigestAlgorithm digestAlgorithm) {
        if (spec == null) {
            spec = InventorySpec.SPEC_1_1;
        }
        return switch (spec) {
            case SPEC_1_0 -> new InventoryV10(id, digestAlgorithm);
            case SPEC_1_1 -> new InventoryV11(id, digestAlgorithm);
            case SPEC_2_0 -> new InventoryV20(id, digestAlgorithm);
        };
    }

    /**
     * Creates a new empty inventory using the default OCFL specification (OCFL 1.1) and SHA-512.
     *
     * @param id object identifier
     * @return a new inventory instance
     */
    static Inventory create(String id) {
        return create(id, OcflVersion.DEFAULT, DigestAlgorithm.SHA512);
    }

    /**
     * Creates a new empty inventory using default settings.
     *
     * @return a new inventory instance
     */
    static Inventory create() {
        return new InventoryV11();
    }

    /**
     * Returns an {@link InventoryFactory} for the specified {@link OcflVersion}.
     *
     * @param version OCFL version
     * @return matching inventory factory
     */
    static InventoryFactory factory(OcflVersion version) {
        return InventoryFactory.forVersion(version);
    }

    /**
     * Returns the default {@link InventoryFactory} (OCFL 1.1).
     *
     * @return default inventory factory
     */
    static InventoryFactory factory() {
        return InventoryFactory.defaultFactory();
    }

    /**
     * Parses an {@link Inventory} from a JSON string.
     *
     * @param json JSON content string
     * @return parsed inventory instance
     * @throws RuntimeException if parsing fails
     */
    static Inventory fromJson(String json) {
        try {
            return OBJECT_MAPPER.readValue(json, Inventory.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Inventory from JSON: " + e.getMessage(), e);
        }
    }

    /**
     * Parses an {@link Inventory} from a JSON byte array.
     *
     * @param jsonBytes JSON content bytes
     * @return parsed inventory instance
     * @throws RuntimeException if parsing fails
     */
    static Inventory fromJson(byte[] jsonBytes) {
        try {
            return OBJECT_MAPPER.readValue(jsonBytes, Inventory.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Inventory from JSON bytes: " + e.getMessage(), e);
        }
    }

    /**
     * Parses an {@link Inventory} from an {@link InputStream}.
     *
     * @param in input stream containing JSON
     * @return parsed inventory instance
     * @throws RuntimeException if parsing fails
     */
    static Inventory fromJson(InputStream in) {
        try {
            return OBJECT_MAPPER.readValue(in, Inventory.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Inventory from InputStream: " + e.getMessage(), e);
        }
    }

    /**
     * Parses an {@link Inventory} from a file on disk.
     *
     * @param path path to the {@code inventory.json} file
     * @return parsed inventory instance
     * @throws RuntimeException if reading or parsing fails
     */
    static Inventory fromFile(Path path) {
        try (InputStream in = Files.newInputStream(path)) {
            return fromJson(in);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Inventory from file " + path + ": " + e.getMessage(), e);
        }
    }
}
