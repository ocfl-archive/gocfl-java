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

import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

/**
 * Interface for extracting files, version snapshots, and complete metadata from an OCFL object.
 */
public interface Extractor extends Closeable {

    /**
     * Extracts a specific version of the object into the destination virtual filesystem.
     *
     * @param version      version number to extract (or {@code null} for HEAD)
     * @param withManifest whether to also extract manifest files
     * @param area         extension area name (or {@code null}/empty for base state)
     * @throws IOException if extraction fails
     */
    void extract(VersionNumber version, boolean withManifest, String area) throws IOException;

    /**
     * Sets the {@link OcflObject} to extract from.
     *
     * @param object target object
     * @return this extractor
     */
    Extractor withObject(OcflObject object);

    /**
     * Sets the destination virtual filesystem to receive extracted files.
     *
     * @param destFS destination filesystem
     * @return this extractor
     */
    Extractor withDestFS(ExtensionFileSystem destFS);

    /**
     * Opens an {@link InputStream} for a logical file in the object's HEAD state.
     *
     * @param name logical file path
     * @return input stream
     * @throws IOException if file cannot be opened
     */
    InputStream getFileReader(String name) throws IOException;

    /**
     * Returns structured metadata of the object.
     *
     * @return metadata descriptor
     * @throws IOException if retrieval fails
     */
    Metadata getMetadata() throws IOException;
}
