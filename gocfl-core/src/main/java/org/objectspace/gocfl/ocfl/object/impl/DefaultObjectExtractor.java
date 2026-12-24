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
package org.objectspace.gocfl.ocfl.object.impl;

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.Versions;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.OcflObject;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;

/**
 * Standard implementation of {@link Extractor} for exporting version states and reading file streams.
 */
public class DefaultObjectExtractor implements Extractor {

    private OcflObject object;
    private WritableFileSystem destFS;

    /**
     * Constructs a new unattached {@code DefaultObjectExtractor}.
     */
    public DefaultObjectExtractor() {
    }

    /**
     * Constructs a new {@code DefaultObjectExtractor} bound to the given {@link OcflObject}.
     *
     * @param object the object to extract from
     */
    public DefaultObjectExtractor(OcflObject object) {
        this.object = object;
    }

    @Override
    public Extractor withObject(OcflObject object) {
        this.object = object;
        return this;
    }

    @Override
    public Extractor withDestFS(WritableFileSystem destFS) {
        this.destFS = destFS;
        return this;
    }

    @Override
    public void extract(VersionNumber versionNumber, boolean withManifest, String area) throws IOException {
        if (object == null) {
            throw new IllegalStateException("OcflObject must be set before extract()");
        }
        if (destFS == null) {
            throw new IllegalStateException("Destination filesystem destFS must be set before extract()");
        }

        Inventory inventory = object.getInventory();
        if (inventory == null) {
            throw new IOException("Cannot extract: object has no inventory");
        }

        VersionNumber targetVersion = (versionNumber != null && versionNumber.isValid() && !versionNumber.isLatest()) ? versionNumber : inventory.getHead();
        Versions versions = inventory.getVersions();
        if (versions == null || !versions.hasVersion(targetVersion)) {
            throw new FileNotFoundException("Version " + targetVersion + " not found in object " + inventory.getId());
        }

        Version version = versions.getVersion(targetVersion);
        State state = version.getState();
        Manifest manifest = inventory.getManifest();
        ReadOnlyFileSystem readFS = object.getReadFS();
        org.objectspace.gocfl.ocfl.extension.ExtensionManager extManager = object.getExtensionManager();

        if (state != null && manifest != null) {
            for (Map.Entry<String, List<String>> entry : state.getMap().entrySet()) {
                String digest = entry.getKey();
                List<String> logicalPaths = entry.getValue();
                List<String> physicalPaths = manifest.getFiles(digest);

                if (physicalPaths.isEmpty()) {
                    throw new FileNotFoundException("Physical file not found in manifest for digest: " + digest);
                }

                String sourcePhysicalPath = physicalPaths.get(0);
                for (String logicalPath : logicalPaths) {
                    String destPath = logicalPath;
                    if (extManager != null) {
                        destPath = extManager.buildObjectExtractPath(object, targetVersion, logicalPath, area);
                    }
                    if (destPath == null || destPath.isBlank()) {
                        continue;
                    }
                    try (InputStream in = FileSystemUtils.openInputStream(readFS, sourcePhysicalPath);
                         OutputStream out = FileSystemUtils.createOutputStream(destFS, destPath)) {
                        in.transferTo(out);
                    }
                }
            }
        }
    }

    @Override
    public InputStream getFileReader(String name) throws IOException {
        if (object == null) {
            throw new IllegalStateException("OcflObject must be set");
        }
        Inventory inventory = object.getInventory();
        if (inventory == null) {
            throw new IOException("Object has no inventory");
        }

        VersionNumber head = inventory.getHead();
        Versions versions = inventory.getVersions();
        if (versions == null || !versions.hasVersion(head)) {
            throw new FileNotFoundException("Head version not found");
        }

        Version version = versions.getVersion(head);
        State state = version.getState();
        Manifest manifest = inventory.getManifest();

        if (state != null && manifest != null) {
            String digest = state.getDigest(name);
            if (digest != null) {
                List<String> physicalPaths = manifest.getFiles(digest);
                if (!physicalPaths.isEmpty()) {
                    return FileSystemUtils.openInputStream(object.getReadFS(), physicalPaths.get(0));
                }
            }
        }

        throw new FileNotFoundException("File not found in object state: " + name);
    }

    @Override
    public Metadata getMetadata() throws IOException {
        if (object == null || object.getInventory() == null) {
            throw new IOException("OcflObject or inventory is null");
        }
        return object.getInventory().extractMetadata();
    }

    @Override
    public void close() throws IOException {
        // No-op
    }
}
