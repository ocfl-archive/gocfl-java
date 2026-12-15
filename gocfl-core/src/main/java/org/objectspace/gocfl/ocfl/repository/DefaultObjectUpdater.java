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
import org.objectspace.gocfl.ocfl.object.VersionWriter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Standard implementation of {@link ObjectUpdater} delegating to an underlying {@link VersionWriter}.
 */
public class DefaultObjectUpdater implements ObjectUpdater {

    private final VersionWriter versionWriter;

    public DefaultObjectUpdater(VersionWriter versionWriter) {
        this.versionWriter = Objects.requireNonNull(versionWriter, "versionWriter must not be null");
    }

    @Override
    public ObjectUpdater addPath(Path sourcePath, String logicalPath) throws IOException {
        Objects.requireNonNull(sourcePath, "sourcePath must not be null");
        Objects.requireNonNull(logicalPath, "logicalPath must not be null");
        try (InputStream in = Files.newInputStream(sourcePath)) {
            versionWriter.addReader(in, List.of(normalizePath(logicalPath)), "", false, false);
        }
        return this;
    }

    @Override
    public ObjectUpdater addFolder(Path sourceDir) throws IOException {
        Objects.requireNonNull(sourceDir, "sourceDir must not be null");
        if (!Files.isDirectory(sourceDir)) {
            throw new IllegalArgumentException("sourceDir must be an existing directory: " + sourceDir);
        }
        try (Stream<Path> stream = Files.walk(sourceDir)) {
            List<Path> files = stream.filter(Files::isRegularFile).toList();
            for (Path file : files) {
                String relPath = sourceDir.relativize(file).toString().replace('\\', '/');
                addPath(file, relPath);
            }
        }
        return this;
    }

    @Override
    public ObjectUpdater addFolder(ExtensionFileSystem sourceFS) throws IOException {
        Objects.requireNonNull(sourceFS, "sourceFS must not be null");
        versionWriter.addFolder(sourceFS, true, "");
        return this;
    }

    @Override
    public ObjectUpdater addData(byte[] data, String logicalPath) throws IOException {
        Objects.requireNonNull(data, "data must not be null");
        Objects.requireNonNull(logicalPath, "logicalPath must not be null");
        versionWriter.addData(data, normalizePath(logicalPath));
        return this;
    }

    @Override
    public ObjectUpdater addData(String content, String logicalPath) throws IOException {
        Objects.requireNonNull(content, "content must not be null");
        Objects.requireNonNull(logicalPath, "logicalPath must not be null");
        versionWriter.addData(content, normalizePath(logicalPath));
        return this;
    }

    @Override
    public ObjectUpdater addStream(InputStream inputStream, String logicalPath) throws IOException {
        Objects.requireNonNull(inputStream, "inputStream must not be null");
        Objects.requireNonNull(logicalPath, "logicalPath must not be null");
        versionWriter.addReader(inputStream, List.of(normalizePath(logicalPath)), "", false, false);
        return this;
    }

    @Override
    public ObjectUpdater removeFile(String logicalPath) throws IOException {
        Objects.requireNonNull(logicalPath, "logicalPath must not be null");
        versionWriter.delete(normalizePath(logicalPath));
        return this;
    }

    @Override
    public ObjectUpdater renameFile(String sourceLogicalPath, String destLogicalPath) throws IOException {
        Objects.requireNonNull(sourceLogicalPath, "sourceLogicalPath must not be null");
        Objects.requireNonNull(destLogicalPath, "destLogicalPath must not be null");
        versionWriter.rename(normalizePath(sourceLogicalPath), normalizePath(destLogicalPath));
        return this;
    }

    @Override
    public ObjectUpdater withFixity(Collection<DigestAlgorithm> algorithms) {
        if (algorithms != null && !algorithms.isEmpty()) {
            versionWriter.withFixity(algorithms);
        }
        return this;
    }

    private static String normalizePath(String path) {
        String clean = path.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return clean;
    }
}
