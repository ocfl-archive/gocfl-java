package org.gocfl.ocfl.extension.io;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.CharArrayReader;
import java.io.CharArrayWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.StringReader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Modern virtual file system abstraction for OCFL extension I/O.
 * <p>
 * Supports standard {@link java.nio.file.Path}, {@link java.nio.file.FileSystem},
 * and high-performance in-memory virtual file systems for unit testing and streaming architectures.
 */
public interface ExtensionFileSystem extends AutoCloseable {

    /**
     * Checks if a file or directory exists at the relative path.
     *
     * @param path relative path within this file system
     * @return {@code true} if present, {@code false} otherwise
     */
    boolean exists(String path);

    /**
     * Checks if the path represents a directory.
     *
     * @param path relative path within this file system
     * @return {@code true} if a directory exists at the path
     */
    boolean isDirectory(String path);

    /**
     * Lists sub-directory names located directly under the given path.
     *
     * @param path directory path (e.g. "." or "extensions")
     * @return list of directory names
     * @throws IOException if an I/O error occurs
     */
    List<String> listDirectories(String path) throws IOException;

    /**
     * Lists all entry names (files and directories) directly under the given path.
     *
     * @param path directory path
     * @return list of entry names
     * @throws IOException if an I/O error occurs
     */
    List<String> listEntries(String path) throws IOException;

    /**
     * Reads the entire contents of a file as a UTF-8 string.
     *
     * @param path relative file path
     * @return string content of the file
     * @throws IOException if reading fails
     */
    String readString(String path) throws IOException;

    /**
     * Opens a {@link Reader} for the specified file.
     *
     * @param path relative file path
     * @return buffered character reader
     * @throws IOException if opening fails
     */
    Reader openReader(String path) throws IOException;

    /**
     * Opens an {@link InputStream} for the specified file.
     *
     * @param path relative file path
     * @return binary input stream
     * @throws IOException if opening fails
     */
    InputStream openInputStream(String path) throws IOException;

    /**
     * Writes UTF-8 string content to the specified file, creating parent directories if necessary.
     *
     * @param path    relative file path
     * @param content text content to write
     * @throws IOException if writing fails
     */
    void writeString(String path, String content) throws IOException;

    /**
     * Creates or overwrites a file and returns a {@link Writer} for UTF-8 character output.
     *
     * @param path relative file path
     * @return character writer
     * @throws IOException if opening fails
     */
    Writer createWriter(String path) throws IOException;

    /**
     * Creates or overwrites a file and returns an {@link OutputStream} for binary output.
     *
     * @param path relative file path
     * @return binary output stream
     * @throws IOException if opening fails
     */
    OutputStream createOutputStream(String path) throws IOException;

    /**
     * Returns a scoped sub-file system rooted at the given sub-directory path.
     *
     * @param subPath relative directory path
     * @return sub-file system
     * @throws IOException if creation fails
     */
    ExtensionFileSystem subFileSystem(String subPath) throws IOException;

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
     * Creates an {@link ExtensionFileSystem} backed by a standard NIO {@link Path}.
     *
     * @param rootPath directory path
     * @return path-backed virtual file system
     */
    static ExtensionFileSystem of(Path rootPath) {
        return new NioPathFileSystem(rootPath);
    }

    /**
     * Creates an {@link ExtensionFileSystem} backed by an NIO {@link FileSystem}.
     *
     * @param fileSystem file system
     * @return file-system-backed virtual file system
     */
    static ExtensionFileSystem of(FileSystem fileSystem) {
        return of(fileSystem.getPath("/"));
    }

    /**
     * Creates a pure in-memory virtual file system.
     *
     * @return in-memory virtual file system
     */
    static ExtensionFileSystem inMemory() {
        return new InMemoryFileSystem();
    }

    // =========================================================================
    // NIO Path Implementation
    // =========================================================================

    /**
     * NIO.2 Path-based virtual filesystem implementation.
     */
    class NioPathFileSystem implements ExtensionFileSystem {
        private final Path root;

        public NioPathFileSystem(Path root) {
            this.root = Objects.requireNonNull(root, "root path must not be null").toAbsolutePath().normalize();
        }

        private Path resolve(String relativePath) {
            if (relativePath == null || relativePath.isEmpty() || ".".equals(relativePath)) {
                return root;
            }
            String clean = relativePath.startsWith("/") ? relativePath.substring(1) : relativePath;
            return root.resolve(clean).normalize();
        }

        @Override
        public boolean exists(String path) {
            return Files.exists(resolve(path));
        }

        @Override
        public boolean isDirectory(String path) {
            return Files.isDirectory(resolve(path));
        }

        @Override
        public List<String> listDirectories(String path) throws IOException {
            Path target = resolve(path);
            if (!Files.exists(target) || !Files.isDirectory(target)) {
                return Collections.emptyList();
            }
            try (Stream<Path> stream = Files.list(target)) {
                return stream.filter(Files::isDirectory)
                        .map(p -> p.getFileName().toString())
                        .sorted()
                        .collect(Collectors.toList());
            }
        }

        @Override
        public List<String> listEntries(String path) throws IOException {
            Path target = resolve(path);
            if (!Files.exists(target) || !Files.isDirectory(target)) {
                return Collections.emptyList();
            }
            try (Stream<Path> stream = Files.list(target)) {
                return stream.map(p -> p.getFileName().toString())
                        .sorted()
                        .collect(Collectors.toList());
            }
        }

        @Override
        public String readString(String path) throws IOException {
            return Files.readString(resolve(path), StandardCharsets.UTF_8);
        }

        @Override
        public Reader openReader(String path) throws IOException {
            return Files.newBufferedReader(resolve(path), StandardCharsets.UTF_8);
        }

        @Override
        public InputStream openInputStream(String path) throws IOException {
            return Files.newInputStream(resolve(path));
        }

        @Override
        public void writeString(String path, String content) throws IOException {
            Path target = resolve(path);
            Path parent = target.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            Files.writeString(target, content, StandardCharsets.UTF_8);
        }

        @Override
        public Writer createWriter(String path) throws IOException {
            Path target = resolve(path);
            Path parent = target.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            return Files.newBufferedWriter(target, StandardCharsets.UTF_8);
        }

        @Override
        public OutputStream createOutputStream(String path) throws IOException {
            Path target = resolve(path);
            Path parent = target.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            return Files.newOutputStream(target);
        }

        @Override
        public ExtensionFileSystem subFileSystem(String subPath) {
            return new NioPathFileSystem(resolve(subPath));
        }
    }

    // =========================================================================
    // In-Memory Virtual Implementation
    // =========================================================================

    /**
     * Pure in-memory virtual filesystem for tests and non-disk workloads.
     */
    class InMemoryFileSystem implements ExtensionFileSystem {
        private final Map<String, byte[]> files;
        private final Set<String> directories;
        private final String basePrefix;

        public InMemoryFileSystem() {
            this(new ConcurrentHashMap<>(), ConcurrentHashMap.newKeySet(), "");
            this.directories.add("");
        }

        private InMemoryFileSystem(Map<String, byte[]> files, Set<String> directories, String basePrefix) {
            this.files = files;
            this.directories = directories;
            this.basePrefix = basePrefix;
        }

        private String normalizePath(String path) {
            if (path == null || path.isEmpty() || ".".equals(path)) {
                return basePrefix;
            }
            String clean = path.replace('\\', '/');
            while (clean.startsWith("/")) {
                clean = clean.substring(1);
            }
            while (clean.endsWith("/") && clean.length() > 1) {
                clean = clean.substring(0, clean.length() - 1);
            }
            if (basePrefix.isEmpty()) {
                return clean;
            }
            return basePrefix + "/" + clean;
        }

        private void ensureDirectory(String dirPath) {
            if (dirPath == null || dirPath.isEmpty()) {
                return;
            }
            directories.add(dirPath);
            int lastSlash = dirPath.lastIndexOf('/');
            if (lastSlash > 0) {
                ensureDirectory(dirPath.substring(0, lastSlash));
            }
        }

        @Override
        public boolean exists(String path) {
            String fullPath = normalizePath(path);
            return files.containsKey(fullPath) || directories.contains(fullPath);
        }

        @Override
        public boolean isDirectory(String path) {
            String fullPath = normalizePath(path);
            return directories.contains(fullPath);
        }

        @Override
        public List<String> listDirectories(String path) {
            String fullPath = normalizePath(path);
            String prefix = fullPath.isEmpty() ? "" : fullPath + "/";
            List<String> subDirs = new ArrayList<>();
            for (String dir : directories) {
                if (dir.startsWith(prefix) && !dir.equals(fullPath)) {
                    String remaining = dir.substring(prefix.length());
                    int slash = remaining.indexOf('/');
                    String directChild = slash >= 0 ? remaining.substring(0, slash) : remaining;
                    if (!directChild.isEmpty() && !subDirs.contains(directChild)) {
                        subDirs.add(directChild);
                    }
                }
            }
            Collections.sort(subDirs);
            return subDirs;
        }

        @Override
        public List<String> listEntries(String path) {
            String fullPath = normalizePath(path);
            String prefix = fullPath.isEmpty() ? "" : fullPath + "/";
            List<String> entries = new ArrayList<>(listDirectories(path));
            for (String file : files.keySet()) {
                if (file.startsWith(prefix)) {
                    String remaining = file.substring(prefix.length());
                    int slash = remaining.indexOf('/');
                    String directChild = slash >= 0 ? remaining.substring(0, slash) : remaining;
                    if (!directChild.isEmpty() && !entries.contains(directChild)) {
                        entries.add(directChild);
                    }
                }
            }
            Collections.sort(entries);
            return entries;
        }

        @Override
        public String readString(String path) throws IOException {
            String fullPath = normalizePath(path);
            byte[] bytes = files.get(fullPath);
            if (bytes == null) {
                throw new IOException("File not found in in-memory file system: " + path);
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }

        @Override
        public Reader openReader(String path) throws IOException {
            return new StringReader(readString(path));
        }

        @Override
        public InputStream openInputStream(String path) throws IOException {
            String fullPath = normalizePath(path);
            byte[] bytes = files.get(fullPath);
            if (bytes == null) {
                throw new IOException("File not found in in-memory file system: " + path);
            }
            return new ByteArrayInputStream(bytes);
        }

        @Override
        public void writeString(String path, String content) {
            String fullPath = normalizePath(path);
            int lastSlash = fullPath.lastIndexOf('/');
            if (lastSlash > 0) {
                ensureDirectory(fullPath.substring(0, lastSlash));
            }
            files.put(fullPath, content.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public Writer createWriter(String path) {
            return new CharArrayWriter() {
                @Override
                public void close() {
                    writeString(path, toString());
                }
            };
        }

        @Override
        public OutputStream createOutputStream(String path) {
            return new ByteArrayOutputStream() {
                @Override
                public void close() {
                    String fullPath = normalizePath(path);
                    int lastSlash = fullPath.lastIndexOf('/');
                    if (lastSlash > 0) {
                        ensureDirectory(fullPath.substring(0, lastSlash));
                    }
                    files.put(fullPath, toByteArray());
                }
            };
        }

        @Override
        public ExtensionFileSystem subFileSystem(String subPath) {
            String fullSubPath = normalizePath(subPath);
            ensureDirectory(fullSubPath);
            return new InMemoryFileSystem(files, directories, fullSubPath);
        }
    }
}
