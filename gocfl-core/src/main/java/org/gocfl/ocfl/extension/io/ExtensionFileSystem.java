package org.gocfl.ocfl.extension.io;

import com.google.common.jimfs.Configuration;
import com.google.common.jimfs.Jimfs;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Standard Java NIO.2 virtual filesystem abstraction for OCFL storage roots, objects, and extensions.
 * <p>
 * Fully native and compatible with {@link java.nio.file.FileSystem}, {@link java.nio.file.Path},
 * and {@link java.nio.file.Files}. Supports local disk filesystems, in-memory NIO.2 filesystems
 * (backed by Google Jimfs), ZIP/JAR filesystems, and cloud/remote NIO.2 providers.
 */
public interface ExtensionFileSystem extends AutoCloseable {

    /**
     * Returns the underlying root {@link Path} of this virtual filesystem.
     *
     * @return root path
     */
    Path getRootPath();

    /**
     * Returns the underlying {@link FileSystem} of this virtual filesystem.
     *
     * @return NIO.2 file system
     */
    default FileSystem getFileSystem() {
        return getRootPath().getFileSystem();
    }

    /**
     * Resolves a path string against the root of this virtual filesystem.
     *
     * @param relativePath relative path string (e.g. "inventory.json" or "v1/content/doc.txt")
     * @return resolved NIO.2 Path
     */
    default Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isEmpty() || ".".equals(relativePath)) {
            return getRootPath();
        }
        String clean = relativePath.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return getRootPath().resolve(clean).normalize();
    }

    /**
     * Resolves a relative {@link Path} against the root of this virtual filesystem.
     *
     * @param relativePath relative path
     * @return resolved NIO.2 Path
     */
    default Path resolve(Path relativePath) {
        if (relativePath == null) {
            return getRootPath();
        }
        if (relativePath.isAbsolute() && relativePath.getFileSystem().equals(getFileSystem())) {
            return relativePath.normalize();
        }
        return resolve(relativePath.toString());
    }

    /**
     * Resolves a path string against the root of this virtual filesystem.
     * Alias for {@link #resolve(String)}.
     *
     * @param path path string
     * @return resolved Path
     */
    default Path getPath(String path) {
        return resolve(path);
    }

    /**
     * Resolves path elements against the root of this virtual filesystem.
     *
     * @param first first path element
     * @param more  additional path elements
     * @return resolved Path
     */
    default Path getPath(String first, String... more) {
        Path p = resolve(first);
        if (more != null) {
            for (String m : more) {
                p = p.resolve(m);
            }
        }
        return p.normalize();
    }

    /**
     * Alias for {@link #resolve(String)}.
     *
     * @param relativePath relative path string
     * @return resolved Path
     */
    default Path toPath(String relativePath) {
        return resolve(relativePath);
    }

    /**
     * Checks if a file or directory exists at the given relative path.
     *
     * @param path relative path within this file system
     * @return {@code true} if present, {@code false} otherwise
     */
    default boolean exists(String path) {
        return Files.exists(resolve(path));
    }

    /**
     * Checks if a file or directory exists at the given path.
     *
     * @param path path within this file system
     * @return {@code true} if present, {@code false} otherwise
     */
    default boolean exists(Path path) {
        return Files.exists(resolve(path));
    }

    /**
     * Checks if the path represents a directory.
     *
     * @param path relative path within this file system
     * @return {@code true} if a directory exists at the path
     */
    default boolean isDirectory(String path) {
        return Files.isDirectory(resolve(path));
    }

    /**
     * Checks if the path represents a directory.
     *
     * @param path path within this file system
     * @return {@code true} if a directory exists at the path
     */
    default boolean isDirectory(Path path) {
        return Files.isDirectory(resolve(path));
    }

    /**
     * Checks if the path represents a regular file.
     *
     * @param path relative path within this file system
     * @return {@code true} if a regular file exists at the path
     */
    default boolean isRegularFile(String path) {
        return Files.isRegularFile(resolve(path));
    }

    /**
     * Checks if the path represents a regular file.
     *
     * @param path path within this file system
     * @return {@code true} if a regular file exists at the path
     */
    default boolean isRegularFile(Path path) {
        return Files.isRegularFile(resolve(path));
    }

    /**
     * Returns the size of the file in bytes.
     *
     * @param path relative path within this file system
     * @return file size in bytes
     * @throws IOException if an I/O error occurs
     */
    default long size(String path) throws IOException {
        return Files.size(resolve(path));
    }

    /**
     * Returns the size of the file in bytes.
     *
     * @param path path within this file system
     * @return file size in bytes
     * @throws IOException if an I/O error occurs
     */
    default long size(Path path) throws IOException {
        return Files.size(resolve(path));
    }

    /**
     * Lists sub-directory names located directly under the given path.
     *
     * @param path directory path (e.g. "." or "extensions")
     * @return list of directory names sorted alphabetically
     * @throws IOException if an I/O error occurs
     */
    default List<String> listDirectories(String path) throws IOException {
        Path target = resolve(path);
        if (!Files.exists(target) || !Files.isDirectory(target)) {
            return Collections.emptyList();
        }
        try (Stream<Path> stream = Files.list(target)) {
            return stream.filter(Files::isDirectory)
                    .map(p -> {
                        Path fn = p.getFileName();
                        return fn != null ? fn.toString() : p.toString();
                    })
                    .sorted()
                    .collect(Collectors.toList());
        }
    }

    /**
     * Lists all entry names (files and directories) directly under the given path.
     *
     * @param path directory path
     * @return list of entry names sorted alphabetically
     * @throws IOException if an I/O error occurs
     */
    default List<String> listEntries(String path) throws IOException {
        Path target = resolve(path);
        if (!Files.exists(target) || !Files.isDirectory(target)) {
            return Collections.emptyList();
        }
        try (Stream<Path> stream = Files.list(target)) {
            return stream.map(p -> {
                        Path fn = p.getFileName();
                        return fn != null ? fn.toString() : p.toString();
                    })
                    .sorted()
                    .collect(Collectors.toList());
        }
    }

    /**
     * Lists all child {@link Path} elements directly under the given path.
     *
     * @param path directory path
     * @return list of child paths
     * @throws IOException if an I/O error occurs
     */
    default List<Path> list(String path) throws IOException {
        Path target = resolve(path);
        if (!Files.exists(target) || !Files.isDirectory(target)) {
            return Collections.emptyList();
        }
        try (Stream<Path> stream = Files.list(target)) {
            return stream.sorted().collect(Collectors.toList());
        }
    }

    /**
     * Lists all child {@link Path} elements directly under the given path.
     *
     * @param path directory path
     * @return list of child paths
     * @throws IOException if an I/O error occurs
     */
    default List<Path> list(Path path) throws IOException {
        Path target = resolve(path);
        if (!Files.exists(target) || !Files.isDirectory(target)) {
            return Collections.emptyList();
        }
        try (Stream<Path> stream = Files.list(target)) {
            return stream.sorted().collect(Collectors.toList());
        }
    }

    /**
     * Recursively walks the file tree rooted at the given path.
     *
     * @param path starting directory path
     * @return stream of paths
     * @throws IOException if an I/O error occurs
     */
    default Stream<Path> walk(String path) throws IOException {
        return Files.walk(resolve(path));
    }

    /**
     * Recursively walks the file tree rooted at the given path.
     *
     * @param path starting directory path
     * @return stream of paths
     * @throws IOException if an I/O error occurs
     */
    default Stream<Path> walk(Path path) throws IOException {
        return Files.walk(resolve(path));
    }

    /**
     * Finds paths matching a predicate in the file tree rooted at the given path.
     *
     * @param path     starting directory path
     * @param maxDepth maximum recursion depth
     * @param matcher  predicate for path and attributes
     * @return stream of matching paths
     * @throws IOException if an I/O error occurs
     */
    default Stream<Path> find(String path, int maxDepth, BiPredicate<Path, BasicFileAttributes> matcher) throws IOException {
        return Files.find(resolve(path), maxDepth, matcher);
    }

    /**
     * Reads the entire contents of a file as a UTF-8 string.
     *
     * @param path relative file path
     * @return string content of the file
     * @throws IOException if reading fails
     */
    default String readString(String path) throws IOException {
        return Files.readString(resolve(path), StandardCharsets.UTF_8);
    }

    /**
     * Reads the entire contents of a file as a UTF-8 string.
     *
     * @param path file path
     * @return string content of the file
     * @throws IOException if reading fails
     */
    default String readString(Path path) throws IOException {
        return Files.readString(resolve(path), StandardCharsets.UTF_8);
    }

    /**
     * Reads all bytes from the specified file.
     *
     * @param path relative file path
     * @return byte array
     * @throws IOException if reading fails
     */
    default byte[] readAllBytes(String path) throws IOException {
        return Files.readAllBytes(resolve(path));
    }

    /**
     * Reads all bytes from the specified file.
     *
     * @param path file path
     * @return byte array
     * @throws IOException if reading fails
     */
    default byte[] readAllBytes(Path path) throws IOException {
        return Files.readAllBytes(resolve(path));
    }

    /**
     * Opens a buffered {@link Reader} for the specified file (UTF-8).
     *
     * @param path relative file path
     * @return buffered character reader
     * @throws IOException if opening fails
     */
    default Reader openReader(String path) throws IOException {
        return Files.newBufferedReader(resolve(path), StandardCharsets.UTF_8);
    }

    /**
     * Opens a buffered {@link Reader} for the specified file (UTF-8).
     *
     * @param path file path
     * @return buffered character reader
     * @throws IOException if opening fails
     */
    default Reader openReader(Path path) throws IOException {
        return Files.newBufferedReader(resolve(path), StandardCharsets.UTF_8);
    }

    /**
     * Opens an {@link InputStream} for the specified file.
     *
     * @param path relative file path
     * @return binary input stream
     * @throws IOException if opening fails
     */
    default InputStream openInputStream(String path) throws IOException {
        return Files.newInputStream(resolve(path));
    }

    /**
     * Opens an {@link InputStream} for the specified file.
     *
     * @param path file path
     * @return binary input stream
     * @throws IOException if opening fails
     */
    default InputStream openInputStream(Path path) throws IOException {
        return Files.newInputStream(resolve(path));
    }

    /**
     * Opens a {@link SeekableByteChannel} for the specified file.
     *
     * @param path    relative file path
     * @param options open options
     * @return byte channel
     * @throws IOException if opening fails
     */
    default SeekableByteChannel openByteChannel(String path, OpenOption... options) throws IOException {
        return Files.newByteChannel(resolve(path), options);
    }

    /**
     * Writes UTF-8 string content to the specified file, creating parent directories if necessary.
     *
     * @param path    relative file path
     * @param content text content to write
     * @throws IOException if writing fails
     */
    default void writeString(String path, String content) throws IOException {
        Path target = resolve(path);
        Path parent = target.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Files.writeString(target, content, StandardCharsets.UTF_8);
    }

    /**
     * Writes UTF-8 string content to the specified file, creating parent directories if necessary.
     *
     * @param path    file path
     * @param content text content to write
     * @throws IOException if writing fails
     */
    default void writeString(Path path, String content) throws IOException {
        Path target = resolve(path);
        Path parent = target.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Files.writeString(target, content, StandardCharsets.UTF_8);
    }

    /**
     * Writes byte array to the specified file, creating parent directories if necessary.
     *
     * @param path  relative file path
     * @param bytes byte content to write
     * @throws IOException if writing fails
     */
    default void writeBytes(String path, byte[] bytes) throws IOException {
        Path target = resolve(path);
        Path parent = target.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Files.write(target, bytes);
    }

    /**
     * Creates or overwrites a file and returns a buffered {@link Writer} for UTF-8 character output.
     *
     * @param path relative file path
     * @return character writer
     * @throws IOException if opening fails
     */
    default Writer createWriter(String path) throws IOException {
        Path target = resolve(path);
        Path parent = target.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        return Files.newBufferedWriter(target, StandardCharsets.UTF_8);
    }

    /**
     * Creates or overwrites a file and returns a buffered {@link Writer} for UTF-8 character output.
     *
     * @param path file path
     * @return character writer
     * @throws IOException if opening fails
     */
    default Writer createWriter(Path path) throws IOException {
        Path target = resolve(path);
        Path parent = target.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        return Files.newBufferedWriter(target, StandardCharsets.UTF_8);
    }

    /**
     * Creates or overwrites a file and returns an {@link OutputStream} for binary output.
     *
     * @param path relative file path
     * @return binary output stream
     * @throws IOException if opening fails
     */
    default OutputStream createOutputStream(String path) throws IOException {
        Path target = resolve(path);
        Path parent = target.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        return Files.newOutputStream(target);
    }

    /**
     * Creates or overwrites a file and returns an {@link OutputStream} for binary output.
     *
     * @param path file path
     * @return binary output stream
     * @throws IOException if opening fails
     */
    default OutputStream createOutputStream(Path path) throws IOException {
        Path target = resolve(path);
        Path parent = target.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        return Files.newOutputStream(target);
    }

    /**
     * Alias for {@link #createOutputStream(String)}.
     *
     * @param path relative file path
     * @return binary output stream
     * @throws IOException if opening fails
     */
    default OutputStream openOutputStream(String path) throws IOException {
        return createOutputStream(path);
    }

    /**
     * Alias for {@link #createWriter(String)}.
     *
     * @param path relative file path
     * @return character writer
     * @throws IOException if opening fails
     */
    default Writer openWriter(String path) throws IOException {
        return createWriter(path);
    }

    /**
     * Creates directories for the specified path, including any necessary but nonexistent parent directories.
     *
     * @param path directory path
     * @throws IOException if directory creation fails
     */
    default void createDirectories(String path) throws IOException {
        Files.createDirectories(resolve(path));
    }

    /**
     * Creates directories for the specified path.
     *
     * @param path directory path
     * @throws IOException if directory creation fails
     */
    default void createDirectories(Path path) throws IOException {
        Files.createDirectories(resolve(path));
    }

    /**
     * Deletes a file or empty directory at the specified path.
     *
     * @param path relative file path
     * @throws IOException if deletion fails
     */
    default void delete(String path) throws IOException {
        Files.delete(resolve(path));
    }

    /**
     * Deletes a file or empty directory if it exists.
     *
     * @param path relative file path
     * @return {@code true} if deleted, {@code false} if not existing
     * @throws IOException if deletion fails
     */
    default boolean deleteIfExists(String path) throws IOException {
        return Files.deleteIfExists(resolve(path));
    }

    /**
     * Copies a file from source path to target path.
     *
     * @param source source path within this filesystem
     * @param target target path within this filesystem
     * @throws IOException if copying fails
     */
    default void copy(String source, String target) throws IOException {
        Path src = resolve(source);
        Path dst = resolve(target);
        Path parent = dst.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Files.copy(src, dst);
    }

    /**
     * Returns a scoped sub-filesystem rooted at the given sub-directory path.
     *
     * @param subPath relative directory path
     * @return sub-filesystem
     * @throws IOException if creation fails
     */
    default ExtensionFileSystem subFileSystem(String subPath) throws IOException {
        Path target = resolve(subPath);
        if (!Files.exists(target)) {
            Files.createDirectories(target);
        }
        return of(target);
    }

    /**
     * Returns a scoped sub-filesystem rooted at the given sub-directory path.
     *
     * @param subPath directory path
     * @return sub-filesystem
     * @throws IOException if creation fails
     */
    default ExtensionFileSystem subFileSystem(Path subPath) throws IOException {
        Path target = resolve(subPath);
        if (!Files.exists(target)) {
            Files.createDirectories(target);
        }
        return of(target);
    }

    /**
     * Closes any open resources associated with this file system.
     */
    @Override
    default void close() throws IOException {
        // Default no-op
    }

    // =========================================================================
    // Static Factories
    // =========================================================================

    /**
     * Creates an {@link ExtensionFileSystem} backed by a standard NIO.2 {@link Path}.
     *
     * @param rootPath directory path
     * @return path-backed virtual file system
     */
    static ExtensionFileSystem of(Path rootPath) {
        return new NioPathFileSystem(rootPath);
    }

    /**
     * Creates an {@link ExtensionFileSystem} backed by an NIO.2 {@link FileSystem}.
     *
     * @param fileSystem file system
     * @return file-system-backed virtual file system
     */
    static ExtensionFileSystem of(FileSystem fileSystem) {
        Objects.requireNonNull(fileSystem, "fileSystem must not be null");
        Path root = fileSystem.getRootDirectories().iterator().hasNext()
                ? fileSystem.getRootDirectories().iterator().next()
                : fileSystem.getPath("/");
        return of(root);
    }

    /**
     * Creates an {@link ExtensionFileSystem} backed by an NIO.2 {@link FileSystem} rooted at a subfolder.
     *
     * @param fileSystem    file system
     * @param rootDirectory root directory within the file system
     * @return virtual file system
     */
    static ExtensionFileSystem of(FileSystem fileSystem, String rootDirectory) {
        Objects.requireNonNull(fileSystem, "fileSystem must not be null");
        return of(fileSystem.getPath(rootDirectory));
    }

    /**
     * Creates a high-performance in-memory NIO.2 virtual filesystem backed by Google Jimfs.
     *
     * @return in-memory NIO.2 virtual file system
     */
    static ExtensionFileSystem inMemory() {
        Configuration config = Configuration.unix().toBuilder().setWorkingDirectory("/").build();
        FileSystem jimfs = Jimfs.newFileSystem(config);
        return new InMemoryNioFileSystem(jimfs);
    }

    /**
     * Creates a named in-memory NIO.2 virtual filesystem backed by Google Jimfs.
     *
     * @param name unique name for the in-memory filesystem
     * @return in-memory NIO.2 virtual file system
     */
    static ExtensionFileSystem inMemory(String name) {
        Configuration config = Configuration.unix().toBuilder().setWorkingDirectory("/").build();
        FileSystem jimfs = Jimfs.newFileSystem(name, config);
        return new InMemoryNioFileSystem(jimfs);
    }

    /**
     * Creates a temporary directory backed virtual filesystem on the local default filesystem.
     *
     * @param prefix temp directory prefix
     * @return temp directory virtual filesystem
     * @throws IOException if creation fails
     */
    static ExtensionFileSystem ofTempDirectory(String prefix) throws IOException {
        Path tempDir = Files.createTempDirectory(prefix != null ? prefix : "gocfl-temp");
        return of(tempDir);
    }

    // =========================================================================
    // NIO Path Implementation
    // =========================================================================

    /**
     * Standard NIO.2 Path-based virtual filesystem implementation.
     */
    class NioPathFileSystem implements ExtensionFileSystem {
        protected final Path root;

        public NioPathFileSystem(Path root) {
            this.root = Objects.requireNonNull(root, "root path must not be null").toAbsolutePath().normalize();
        }

        @Override
        public Path getRootPath() {
            return root;
        }

        @Override
        public Path resolve(String relativePath) {
            if (relativePath == null || relativePath.isEmpty() || ".".equals(relativePath)) {
                return root;
            }
            String clean = relativePath.replace('\\', '/');
            while (clean.startsWith("/")) {
                clean = clean.substring(1);
            }
            return root.resolve(clean).normalize();
        }

        @Override
        public Path resolve(Path relativePath) {
            if (relativePath == null) {
                return root;
            }
            if (relativePath.isAbsolute() && relativePath.getFileSystem().equals(root.getFileSystem())) {
                return relativePath.normalize();
            }
            return resolve(relativePath.toString());
        }

        @Override
        public ExtensionFileSystem subFileSystem(String subPath) throws IOException {
            Path target = resolve(subPath);
            if (!Files.exists(target)) {
                Files.createDirectories(target);
            }
            return new NioPathFileSystem(target);
        }

        @Override
        public ExtensionFileSystem subFileSystem(Path subPath) throws IOException {
            Path target = resolve(subPath);
            if (!Files.exists(target)) {
                Files.createDirectories(target);
            }
            return new NioPathFileSystem(target);
        }
    }

    /**
     * In-memory NIO.2 virtual filesystem managing the lifecycle of an underlying memory {@link FileSystem}.
     */
    class InMemoryNioFileSystem extends NioPathFileSystem {
        private final FileSystem underlyingFs;

        public InMemoryNioFileSystem(FileSystem underlyingFs) {
            super(underlyingFs.getPath("/").normalize());
            this.underlyingFs = underlyingFs;
        }

        @Override
        public void close() throws IOException {
            if (underlyingFs != null && underlyingFs.isOpen()) {
                underlyingFs.close();
            }
        }
    }
}
