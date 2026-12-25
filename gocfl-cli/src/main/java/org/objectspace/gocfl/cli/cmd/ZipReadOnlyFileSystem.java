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
package org.objectspace.gocfl.cli.cmd;

import org.objectspace.filesystem.FileInfo;
import org.objectspace.filesystem.ReadOnlyFileSystem;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * {@link ReadOnlyFileSystem} implementation backed directly by a ZIP archive via NIO
 * {@link FileSystems#newFileSystem(Path, Map)}, avoiding full extraction to disk.
 */
final class ZipReadOnlyFileSystem implements ReadOnlyFileSystem {

    private final FileSystem zipFs;
    private final Path root;
    private final boolean ownsFileSystem;

    private ZipReadOnlyFileSystem(FileSystem zipFs, Path root, boolean ownsFileSystem) {
        this.zipFs = zipFs;
        this.root = root;
        this.ownsFileSystem = ownsFileSystem;
    }

    static ZipReadOnlyFileSystem openArchive(Path zipPath) throws IOException {
        Objects.requireNonNull(zipPath, "zipPath must not be null");
        FileSystem zipFs = FileSystems.newFileSystem(zipPath, Map.of());
        Path root = zipFs.getPath("/").toAbsolutePath().normalize();
        return new ZipReadOnlyFileSystem(zipFs, root, true);
    }

    private Path resolve(String path) throws IOException {
        Objects.requireNonNull(path, "path must not be null");
        if (path.indexOf('\\') >= 0 || path.startsWith("/") || path.indexOf(':') >= 0) {
            throw new AccessDeniedException(path, null, "path must be relative to the filesystem root");
        }
        Path result = root;
        if (path.isEmpty() || path.equals(".")) {
            return result;
        }
        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals(".")) {
                continue;
            }
            if (part.equals("..")) {
                throw new AccessDeniedException(path, null, "parent traversal is not allowed");
            }
            result = result.resolve(part);
        }
        Path normalized = result.normalize();
        if (!normalized.startsWith(root)) {
            throw new AccessDeniedException(path, null, "path leaves the filesystem root");
        }
        return normalized;
    }

    private static String entryName(Path path) {
        Path fileName = path.getFileName();
        if (fileName == null) {
            return "";
        }
        String name = fileName.toString();
        while (name.endsWith("/")) {
            name = name.substring(0, name.length() - 1);
        }
        return name;
    }

    private FileInfo info(Path path) throws IOException {
        BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
        String name = entryName(path);
        return new FileInfo(
                name.isEmpty() ? "/" : name,
                attrs.size(),
                attrs.isDirectory(),
                attrs.lastModifiedTime().toInstant()
        );
    }

    @Override
    public InputStream open(String path) throws IOException {
        return Files.newInputStream(resolve(path));
    }

    @Override
    public List<FileInfo> readDir(String path) throws IOException {
        Path dir = resolve(path);
        if (!Files.isDirectory(dir)) {
            throw new NotDirectoryException(path);
        }
        try (var stream = Files.list(dir)) {
            List<Path> children = stream
                    .sorted(Comparator.comparing(ZipReadOnlyFileSystem::entryName))
                    .toList();
            List<FileInfo> out = new ArrayList<>(children.size());
            for (Path child : children) {
                out.add(info(child));
            }
            return List.copyOf(out);
        }
    }

    @Override
    public FileInfo stat(String path) throws IOException {
        return info(resolve(path));
    }

    @Override
    public ReadOnlyFileSystem sub(String path) throws IOException {
        Path subRoot = resolve(path);
        if (!Files.isDirectory(subRoot)) {
            throw new NotDirectoryException(path);
        }
        return new ZipReadOnlyFileSystem(zipFs, subRoot, false);
    }

    @Override
    public void close() throws IOException {
        if (ownsFileSystem) {
            zipFs.close();
        }
    }
}
