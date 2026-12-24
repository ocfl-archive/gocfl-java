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

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Interface for mutating an OCFL object version: adding, modifying, renaming, and deleting files,
 * computing fixities and writing updated inventories.
 */
public interface VersionWriter extends Closeable {

    /**
     * Initializes the version writer with user metadata and commit message.
     *
     * @param message     commit message
     * @param userName    user name
     * @param userAddress user email or URI address
     * @throws IOException if initialization fails
     */
    void init(String message, String userName, String userAddress) throws IOException;

    /**
     * Configures auxiliary fixity digest algorithms to compute and record during file staging.
     *
     * @param algorithms collection of fixity digest algorithms
     * @return this writer instance for chaining
     */
    default VersionWriter withFixity(java.util.Collection<org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm> algorithms) {
        return this;
    }

    /**
     * Configures auxiliary fixity digest algorithms to compute and record during file staging.
     *
     * @param algorithms array of fixity digest algorithms
     * @return this writer instance for chaining
     */
    default VersionWriter withFixity(org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm... algorithms) {
        return withFixity(java.util.List.of(algorithms));
    }

    /**
     * Adds all files from a source directory into the current version state.
     *
     * @param sourceFS       source virtual filesystem
     * @param checkDuplicate whether to check and deduplicate existing digests
     * @param area           extension area name (e.g. "" or "data")
     * @throws IOException if adding fails
     */
    void addFolder(ReadOnlyFileSystem sourceFS, boolean checkDuplicate, String area) throws IOException;

    /**
     * Adds a single file from a source filesystem into the current version state.
     *
     * @param sourceFS        source virtual filesystem
     * @param path            source relative file path
     * @param checkDuplicate  whether to deduplicate
     * @param area            extension area name
     * @param noExtensionHook if true, skip extension path hooks
     * @param isDir           whether the path is a directory
     * @throws IOException if adding fails
     */
    void addFile(ReadOnlyFileSystem sourceFS, String path, boolean checkDuplicate, String area, boolean noExtensionHook, boolean isDir) throws IOException;

    /**
     * Adds raw byte data as a file into the current version state.
     *
     * @param data            byte array content
     * @param path            target virtual file path
     * @param checkDuplicate  whether to deduplicate
     * @param area            extension area name
     * @param noExtensionHook if true, skip extension hooks
     * @param isDir           whether path represents a directory
     * @throws IOException if adding fails
     */
    void addData(byte[] data, String path, boolean checkDuplicate, String area, boolean noExtensionHook, boolean isDir) throws IOException;

    /**
     * Adds string text data as a file with UTF-8 encoding and duplicate detection.
     *
     * @param text content string
     * @param path target virtual file path
     * @throws IOException if adding fails
     */
    default void addData(String text, String path) throws IOException {
        addData(text.getBytes(java.nio.charset.StandardCharsets.UTF_8), path, true, "", false, false);
    }

    /**
     * Adds raw byte data as a file with duplicate detection.
     *
     * @param data byte array content
     * @param path target virtual file path
     * @throws IOException if adding fails
     */
    default void addData(byte[] data, String path) throws IOException {
        addData(data, path, true, "", false, false);
    }

    /**
     * Removes a file from the logical version state.
     *
     * @param path logical file path to remove
     * @throws IOException if deletion fails
     */
    default void delete(String path) throws IOException {
        deleteFile(path, "");
    }

    /**
     * Renames / moves a file within the logical version state.
     *
     * @param source source logical file path
     * @param dest   destination logical file path
     * @throws IOException if renaming fails
     */
    default void rename(String source, String dest) throws IOException {
        renameFile(source, dest, "");
    }

    /**
     * Streams data from an {@link InputStream} into the version content directory and state.
     *
     * @param input           input stream to read from
     * @param files           list of external/logical file paths
     * @param area            extension area name
     * @param noExtensionHook if true, skip extension hooks
     * @param isDir           whether it is a directory
     * @return calculated digest string of the stream
     * @throws IOException if stream processing fails
     */
    String addReader(InputStream input, List<String> files, String area, boolean noExtensionHook, boolean isDir) throws IOException;

    /**
     * Removes a file from the logical version state.
     *
     * @param virtualFilename logical file path to remove
     * @param digest          optional expected digest
     * @throws IOException if deletion fails
     */
    void deleteFile(String virtualFilename, String digest) throws IOException;

    /**
     * Renames / moves a file within the logical version state.
     *
     * @param virtualFilenameSource source logical file path
     * @param virtualFilenameDest   destination logical file path
     * @param digest                optional expected digest
     * @throws IOException if renaming fails
     */
    void renameFile(String virtualFilenameSource, String virtualFilenameDest, String digest) throws IOException;

    /**
     * Returns the object ID being mutated.
     *
     * @return object ID
     */
    String getId();

    /**
     * Returns the active virtual filesystem for this version.
     *
     * @return virtual filesystem
     */
    WritableFileSystem getFS();

    /**
     * Begins an extension area scope.
     *
     * @param area area name
     */
    void beginArea(String area);

    /**
     * Ends the current extension area scope.
     *
     * @throws IOException if error occurs
     */
    void endArea() throws IOException;

    /**
     * Builds a {@link NamesInfo} descriptor for the given file paths and area.
     *
     * @param files file paths
     * @param area  area name
     * @return constructed NamesInfo
     * @throws IOException if path resolution fails
     */
    NamesInfo buildNames(List<String> files, String area) throws IOException;

    /**
     * Sets the associated {@link OcflObject}.
     *
     * @param object target object
     * @return this writer
     */
    VersionWriter withObject(OcflObject object);

    /**
     * Sets whether to echo operations (e.g. echo deletes).
     *
     * @param echo echo flag
     * @return this writer
     */
    VersionWriter withEcho(boolean echo);

    /**
     * Returns the associated {@link OcflObject}.
     *
     * @return OCFL object
     */
    OcflObject getObject();
}
