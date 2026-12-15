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
package org.objectspace.gocfl.ocfl.repository;

import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Collection;

/**
 * Fluent builder interface for staging mutations within an OCFL object version update.
 */
public interface ObjectUpdater {

    /**
     * Adds an external file from the local filesystem to the object's version state.
     *
     * @param sourcePath  path to the file on disk
     * @param logicalPath destination logical path inside the OCFL object
     * @return this updater for chaining
     * @throws IOException if the file cannot be read
     */
    ObjectUpdater addPath(Path sourcePath, String logicalPath) throws IOException;

    /**
     * Adds all files from a directory on the local filesystem to the object's version state.
     *
     * @param sourceDir directory containing files to ingest
     * @return this updater for chaining
     * @throws IOException if reading the directory fails
     */
    ObjectUpdater addFolder(Path sourceDir) throws IOException;

    /**
     * Adds all files from a virtual filesystem to the object's version state.
     *
     * @param sourceFS virtual filesystem
     * @return this updater for chaining
     * @throws IOException if reading files fails
     */
    ObjectUpdater addFolder(ExtensionFileSystem sourceFS) throws IOException;

    /**
     * Adds raw byte data as a file into the object's version state.
     *
     * @param data        binary content
     * @param logicalPath destination logical path inside the OCFL object
     * @return this updater for chaining
     * @throws IOException if adding fails
     */
    ObjectUpdater addData(byte[] data, String logicalPath) throws IOException;

    /**
     * Adds a text string as a UTF-8 encoded file into the object's version state.
     *
     * @param content     text content
     * @param logicalPath destination logical path inside the OCFL object
     * @return this updater for chaining
     * @throws IOException if adding fails
     */
    ObjectUpdater addData(String content, String logicalPath) throws IOException;

    /**
     * Streams content from an {@link InputStream} directly into the object's version state.
     *
     * @param inputStream binary input stream
     * @param logicalPath destination logical path inside the OCFL object
     * @return this updater for chaining
     * @throws IOException if streaming fails
     */
    ObjectUpdater addStream(InputStream inputStream, String logicalPath) throws IOException;

    /**
     * Removes a file from the object's logical state in this new version.
     * (The physical file remains preserved in prior versions).
     *
     * @param logicalPath logical file path to remove
     * @return this updater for chaining
     * @throws IOException if deletion fails
     */
    ObjectUpdater removeFile(String logicalPath) throws IOException;

    /**
     * Renames or moves a file in the object's logical state in this new version.
     *
     * @param sourceLogicalPath source logical file path
     * @param destLogicalPath   destination logical file path
     * @return this updater for chaining
     * @throws IOException if renaming fails
     */
    ObjectUpdater renameFile(String sourceLogicalPath, String destLogicalPath) throws IOException;

    /**
     * Configures auxiliary fixity digest algorithms to compute during this update.
     *
     * @param algorithms collection of digest algorithms
     * @return this updater for chaining
     */
    ObjectUpdater withFixity(Collection<DigestAlgorithm> algorithms);

    /**
     * Configures auxiliary fixity digest algorithms to compute during this update.
     *
     * @param algorithms array of digest algorithms
     * @return this updater for chaining
     */
    default ObjectUpdater withFixity(DigestAlgorithm... algorithms) {
        return withFixity(java.util.List.of(algorithms));
    }
}
