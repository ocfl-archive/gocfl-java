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

import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.Closeable;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.FileSystem;
import java.nio.file.Path;
import java.util.List;

/**
 * Main interface representing an OCFL Object.
 * <p>
 * Handles the high-level orchestration of object operations such as initialization,
 * loading, updating (versioning), extraction, and validation.
 */
public interface OcflObject extends Closeable {

    /**
     * Returns an {@link Extractor} for extracting content from this object.
     *
     * @return extractor instance
     */
    Extractor getExtractor();

    /**
     * Returns an {@link Initializer} for initializing this object.
     *
     * @return initializer instance
     */
    Initializer getInitializer();

    /**
     * Returns a {@link Loader} for loading this object from storage.
     *
     * @return loader instance
     */
    Loader getLoader();

    /**
     * Returns a {@link Validator} for validating this object against the OCFL specification.
     *
     * @return validator instance
     */
    Validator getValidator();

    /**
     * Begins a new version update session.
     *
     * @param message     commit message for the new version
     * @param userName    committer name
     * @param userAddress committer email / address
     * @param echo        whether to echo deletions
     * @return a {@link VersionWriter} for staging files and finalizing the version
     * @throws IOException if update cannot be started
     */
    VersionWriter startUpdate(String message, String userName, String userAddress, boolean echo) throws IOException;

    /**
     * Begins a new version update session with echo disabled.
     *
     * @param message     commit message for the new version
     * @param userName    committer name
     * @param userAddress committer email / address
     * @return a {@link VersionWriter} for staging files and finalizing the version
     * @throws IOException if update cannot be started
     */
    default VersionWriter startUpdate(String message, String userName, String userAddress) throws IOException {
        return startUpdate(message, userName, userAddress, false);
    }

    /**
     * Sets the inventory for this object.
     *
     * @param inventory inventory
     * @return this object for chaining
     */
    OcflObject withInventory(Inventory inventory);

    /**
     * Returns the active {@link Inventory} of this object.
     *
     * @return inventory
     */
    Inventory getInventory();

    /**
     * Sets the extension manager for this object.
     *
     * @param manager extension manager
     * @return this object for chaining
     */
    OcflObject withExtensionManager(ExtensionManager manager);

    /**
     * Returns the extension manager of this object.
     *
     * @return extension manager
     */
    ExtensionManager getExtensionManager();

    /**
     * Sets the read-only virtual filesystem for the object.
     *
     * @param fsys virtual filesystem
     * @return this object for chaining
     */
    OcflObject withReadFS(ExtensionFileSystem fsys);

    /**
     * Sets the read-only filesystem from a standard Java NIO.2 {@link java.nio.file.Path}.
     *
     * @param path source directory path
     * @return this object for chaining
     */
    default OcflObject withReadPath(java.nio.file.Path path) {
        return withReadFS(ExtensionFileSystem.of(path));
    }

    /**
     * Sets the read-only filesystem from a standard Java NIO.2 {@link java.nio.file.FileSystem}.
     *
     * @param fileSystem source filesystem
     * @return this object for chaining
     */
    default OcflObject withReadFS(java.nio.file.FileSystem fileSystem) {
        return withReadFS(ExtensionFileSystem.of(fileSystem));
    }

    /**
     * Returns the read-only virtual filesystem of the object.
     *
     * @return virtual filesystem
     */
    ExtensionFileSystem getReadFS();

    /**
     * Sets the writable virtual filesystem for the object.
     *
     * @param fsys writable virtual filesystem
     * @return this object for chaining
     */
    OcflObject withWriteFS(ExtensionFileSystem fsys);

    /**
     * Sets the writable filesystem from a standard Java NIO.2 {@link java.nio.file.Path}.
     *
     * @param path target directory path
     * @return this object for chaining
     */
    default OcflObject withWritePath(java.nio.file.Path path) {
        return withWriteFS(ExtensionFileSystem.of(path));
    }

    /**
     * Sets the writable filesystem from a standard Java NIO.2 {@link java.nio.file.FileSystem}.
     *
     * @param fileSystem target filesystem
     * @return this object for chaining
     */
    default OcflObject withWriteFS(java.nio.file.FileSystem fileSystem) {
        return withWriteFS(ExtensionFileSystem.of(fileSystem));
    }

    /**
     * Returns the writable virtual filesystem of the object.
     *
     * @return writable virtual filesystem
     */
    ExtensionFileSystem getWriteFS();

    /**
     * Returns the object ID.
     *
     * @return object ID string
     */
    String getId();

    /**
     * Returns the primary digest algorithm of the object.
     *
     * @return digest algorithm
     */
    DigestAlgorithm getDigestAlgorithm();

    /**
     * Returns the OCFL specification version of this object.
     *
     * @return OCFL version
     */
    OcflVersion getVersion();

    /**
     * Returns the target OCFL specification version for upgrading this object on write, if any.
     *
     * @return target OCFL version or {@code null} if no upgrade is scheduled
     */
    default OcflVersion getTargetVersion() {
        return null;
    }

    /**
     * Sets the target OCFL specification version for upgrading this object on the next version write.
     *
     * @param targetVersion target OCFL version
     * @return this object for chaining
     */
    default OcflObject withTargetVersion(OcflVersion targetVersion) {
        return this;
    }

    /**
     * Checks if the object has been modified.
     *
     * @return {@code true} if modified
     */
    boolean isModified();

    /**
     * Returns the validation status containing any collected errors or warnings.
     *
     * @return validation status
     */
    org.objectspace.gocfl.ocfl.validation.ValidationStatus getValidationStatus();

    /**
     * Writes formatted statistical and diagnostic information about the object.
     *
     * @param writer   destination writer
     * @param statInfo list of stat options to include
     * @throws IOException if writing fails
     */
    void stat(Writer writer, List<StatInfo> statInfo) throws IOException;

    /**
     * Creates a new {@link OcflObject} instance for the specified OCFL version.
     *
     * @param version OCFL version
     * @return new object instance
     */
    static OcflObject forVersion(OcflVersion version) {
        return ObjectFactory.forVersion(version).newObject();
    }

    /**
     * Creates a new {@link OcflObject} instance using the default OCFL version (v1.1).
     *
     * @return new object instance
     */
    static OcflObject create() {
        return forVersion(OcflVersion.DEFAULT);
    }
}
