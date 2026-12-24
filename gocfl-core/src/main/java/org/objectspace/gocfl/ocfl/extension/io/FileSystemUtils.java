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
package org.objectspace.gocfl.ocfl.extension.io;

import org.objectspace.filesystem.FileInfo;
import org.objectspace.filesystem.LocalFileSystem;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Helper utilities for working with {@link ReadOnlyFileSystem} and {@link WritableFileSystem}
 * instances from {@code org.objectspace.filesystem}.
 */
public final class FileSystemUtils {

    private FileSystemUtils() {
    }

    /**
     * Normalizes a relative filesystem path for use with {@link ReadOnlyFileSystem}
     * and {@link WritableFileSystem} ({@code /} separators, no leading/trailing slashes,
     * {@code null}/{@code "."} mapped to {@code ""}).
     *
     * @param path raw path string
     * @return normalized relative path
     */
    public static String normalize(String path) {
        if (path == null || path.isEmpty() || ".".equals(path) || "/".equals(path)) {
            return "";
        }
        String clean = path.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        if (clean.isEmpty() || ".".equals(clean)) {
            return "";
        }
        return clean;
    }

    /**
     * Joins two relative path segments with {@code /}.
     *
     * @param base  base relative path
     * @param child child relative path
     * @return joined normalized relative path
     */
    public static String join(String base, String child) {
        String b = normalize(base);
        String c = normalize(child);
        if (b.isEmpty()) {
            return c;
        }
        if (c.isEmpty()) {
            return b;
        }
        return b + "/" + c;
    }

    /**
     * Returns the base name (last segment) of a relative path.
     *
     * @param path relative path
     * @return file or directory name
     */
    public static String fileName(String path) {
        String n = normalize(path);
        int idx = n.lastIndexOf('/');
        return idx < 0 ? n : n.substring(idx + 1);
    }

    /**
     * Returns the parent directory of a relative path, or {@code ""} for root children.
     *
     * @param path relative path
     * @return parent directory path
     */
    public static String parent(String path) {
        String n = normalize(path);
        int idx = n.lastIndexOf('/');
        return idx < 0 ? "" : n.substring(0, idx);
    }

    /**
     * Checks whether a file or directory exists at the given relative path.
     *
     * @param fs   filesystem
     * @param path relative path
     * @return {@code true} if the entry exists
     */
    public static boolean exists(ReadOnlyFileSystem fs, String path) {
        if (fs == null) {
            return false;
        }
        try {
            fs.stat(normalize(path));
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Checks whether the given relative path refers to an existing directory.
     *
     * @param fs   filesystem
     * @param path relative path
     * @return {@code true} if directory exists
     */
    public static boolean isDirectory(ReadOnlyFileSystem fs, String path) {
        if (fs == null) {
            return false;
        }
        try {
            return fs.stat(normalize(path)).directory();
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Checks whether the given relative path refers to an existing regular file.
     *
     * @param fs   filesystem
     * @param path relative path
     * @return {@code true} if regular file exists
     */
    public static boolean isRegularFile(ReadOnlyFileSystem fs, String path) {
        if (fs == null) {
            return false;
        }
        try {
            return !fs.stat(normalize(path)).directory();
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Returns the byte size of the file at the given relative path.
     *
     * @param fs   filesystem
     * @param path relative path
     * @return file size in bytes
     * @throws IOException if the file cannot be inspected
     */
    public static long size(ReadOnlyFileSystem fs, String path) throws IOException {
        return fs.stat(normalize(path)).size();
    }

    /**
     * Lists direct child entries of a directory, returning an empty list if missing or not a directory.
     *
     * @param fs   filesystem
     * @param path relative directory path
     * @return sorted list of child {@link FileInfo} entries
     * @throws IOException if listing fails for reasons other than missing/non-directory
     */
    public static List<FileInfo> list(ReadOnlyFileSystem fs, String path) throws IOException {
        String norm = normalize(path);
        try {
            return fs.readDir(norm);
        } catch (NoSuchFileException | NotDirectoryException e) {
            return Collections.emptyList();
        }
    }

    /**
     * Lists direct sub-directory names sorted alphabetically.
     *
     * @param fs   filesystem
     * @param path relative directory path
     * @return sorted list of directory names
     * @throws IOException if listing fails
     */
    public static List<String> listDirectories(ReadOnlyFileSystem fs, String path) throws IOException {
        List<FileInfo> entries = list(fs, path);
        List<String> dirs = new ArrayList<>();
        for (FileInfo info : entries) {
            if (info.directory()) {
                dirs.add(info.name());
            }
        }
        Collections.sort(dirs);
        return dirs;
    }

    /**
     * Lists all direct child entry names (files and directories) sorted alphabetically.
     *
     * @param fs   filesystem
     * @param path relative directory path
     * @return sorted list of entry names
     * @throws IOException if listing fails
     */
    public static List<String> listEntries(ReadOnlyFileSystem fs, String path) throws IOException {
        List<FileInfo> entries = list(fs, path);
        List<String> names = new ArrayList<>(entries.size());
        for (FileInfo info : entries) {
            names.add(info.name());
        }
        Collections.sort(names);
        return names;
    }

    /**
     * Recursively collects all relative paths (files and directories) under {@code path}.
     *
     * @param fs   filesystem
     * @param path starting relative directory path
     * @return sorted list of relative paths
     * @throws IOException if traversal fails
     */
    public static List<String> walk(ReadOnlyFileSystem fs, String path) throws IOException {
        List<String> result = new ArrayList<>();
        String start = normalize(path);
        if (!exists(fs, start)) {
            return result;
        }
        walkRecursive(fs, start, result, true);
        return result;
    }

    /**
     * Recursively collects all regular file paths under {@code path}.
     *
     * @param fs   filesystem
     * @param path starting relative directory path
     * @return sorted list of relative file paths
     * @throws IOException if traversal fails
     */
    public static List<String> walkFiles(ReadOnlyFileSystem fs, String path) throws IOException {
        List<String> result = new ArrayList<>();
        String start = normalize(path);
        if (!exists(fs, start)) {
            return result;
        }
        walkRecursive(fs, start, result, false);
        return result;
    }

    private static void walkRecursive(ReadOnlyFileSystem fs, String current, List<String> out, boolean includeDirs) throws IOException {
        FileInfo info = fs.stat(current);
        if (!info.directory()) {
            out.add(current);
            return;
        }
        if (includeDirs && !current.isEmpty()) {
            out.add(current);
        }
        for (FileInfo child : list(fs, current)) {
            String childPath = join(current, child.name());
            if (child.directory()) {
                walkRecursive(fs, childPath, out, includeDirs);
            } else {
                out.add(childPath);
            }
        }
    }

    /**
     * Reads the entire file at {@code path} as a UTF-8 string.
     *
     * @param fs   filesystem
     * @param path relative file path
     * @return UTF-8 file contents
     * @throws IOException if reading fails
     */
    public static String readString(ReadOnlyFileSystem fs, String path) throws IOException {
        return new String(fs.readFile(normalize(path)), StandardCharsets.UTF_8);
    }

    /**
     * Reads all bytes from the file at {@code path}.
     *
     * @param fs   filesystem
     * @param path relative file path
     * @return raw bytes
     * @throws IOException if reading fails
     */
    public static byte[] readAllBytes(ReadOnlyFileSystem fs, String path) throws IOException {
        return fs.readFile(normalize(path));
    }

    /**
     * Opens a UTF-8 {@link BufferedReader} for the file at {@code path}.
     *
     * @param fs   filesystem
     * @param path relative file path
     * @return buffered reader
     * @throws IOException if opening fails
     */
    public static BufferedReader openReader(ReadOnlyFileSystem fs, String path) throws IOException {
        return new BufferedReader(new InputStreamReader(fs.open(normalize(path)), StandardCharsets.UTF_8));
    }

    /**
     * Opens an {@link InputStream} for the file at {@code path}.
     *
     * @param fs   filesystem
     * @param path relative file path
     * @return input stream
     * @throws IOException if opening fails
     */
    public static InputStream openInputStream(ReadOnlyFileSystem fs, String path) throws IOException {
        return fs.open(normalize(path));
    }

    /**
     * Writes UTF-8 string content to {@code path}, creating parent directories as needed.
     *
     * @param fs      writable filesystem
     * @param path    relative file path
     * @param content text content
     * @throws IOException if writing fails
     */
    public static void writeString(WritableFileSystem fs, String path, String content) throws IOException {
        fs.writeFile(normalize(path), content.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Writes raw bytes to {@code path}, creating parent directories as needed.
     *
     * @param fs    writable filesystem
     * @param path  relative file path
     * @param bytes byte content
     * @throws IOException if writing fails
     */
    public static void writeBytes(WritableFileSystem fs, String path, byte[] bytes) throws IOException {
        fs.writeFile(normalize(path), bytes);
    }

    /**
     * Creates or truncates {@code path} and returns a UTF-8 {@link BufferedWriter}.
     *
     * @param fs   writable filesystem
     * @param path relative file path
     * @return buffered writer
     * @throws IOException if opening fails
     */
    public static BufferedWriter createWriter(WritableFileSystem fs, String path) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(fs.create(normalize(path)), StandardCharsets.UTF_8));
    }

    /**
     * Creates or truncates {@code path} and returns an {@link OutputStream}.
     *
     * @param fs   writable filesystem
     * @param path relative file path
     * @return output stream
     * @throws IOException if opening fails
     */
    public static OutputStream createOutputStream(WritableFileSystem fs, String path) throws IOException {
        return fs.create(normalize(path));
    }

    /**
     * Ensures that the directory at {@code path} exists (no-op for root {@code ""}).
     *
     * @param fs   writable filesystem
     * @param path relative directory path
     * @throws IOException if directory creation fails
     */
    public static void createDirectories(WritableFileSystem fs, String path) throws IOException {
        String norm = normalize(path);
        if (!norm.isEmpty()) {
            fs.mkdir(norm);
        }
    }

    /**
     * Removes a file or empty directory at {@code path}.
     *
     * @param fs   writable filesystem
     * @param path relative path
     * @throws IOException if removal fails
     */
    public static void delete(WritableFileSystem fs, String path) throws IOException {
        fs.remove(normalize(path));
    }

    /**
     * Removes a file or empty directory if it exists.
     *
     * @param fs   writable filesystem
     * @param path relative path
     * @return {@code true} if removed, {@code false} if it did not exist
     * @throws IOException if removal fails for another reason
     */
    public static boolean deleteIfExists(WritableFileSystem fs, String path) throws IOException {
        String norm = normalize(path);
        try {
            fs.remove(norm);
            return true;
        } catch (NoSuchFileException e) {
            return false;
        }
    }

    /**
     * Copies a single file between filesystems (or within the same filesystem).
     *
     * @param srcFs source filesystem
     * @param src   source relative path
     * @param dstFs destination writable filesystem
     * @param dst   destination relative path
     * @throws IOException if copying fails
     */
    public static void copy(ReadOnlyFileSystem srcFs, String src, WritableFileSystem dstFs, String dst) throws IOException {
        try (InputStream in = srcFs.open(normalize(src));
             OutputStream out = dstFs.create(normalize(dst))) {
            in.transferTo(out);
        }
    }

    /**
     * Copies a single file within the same writable filesystem.
     *
     * @param fs  writable filesystem
     * @param src source relative path
     * @param dst destination relative path
     * @throws IOException if copying fails
     */
    public static void copy(WritableFileSystem fs, String src, String dst) throws IOException {
        copy(fs, src, fs, dst);
    }

    /**
     * Returns a read-only sub-filesystem rooted at {@code subPath}.
     *
     * @param fs      parent filesystem
     * @param subPath relative subdirectory path
     * @return scoped read-only filesystem
     * @throws IOException if scoping fails
     */
    public static ReadOnlyFileSystem subRead(ReadOnlyFileSystem fs, String subPath) throws IOException {
        Objects.requireNonNull(fs, "fs must not be null");
        String norm = normalize(subPath);
        return norm.isEmpty() ? fs : fs.sub(norm);
    }

    /**
     * Ensures {@code subPath} exists and returns a writable sub-filesystem rooted at it.
     *
     * @param fs      parent writable filesystem
     * @param subPath relative subdirectory path
     * @return scoped writable filesystem
     * @throws IOException if directory creation or scoping fails, or if the sub-view is not writable
     */
    public static WritableFileSystem subWrite(WritableFileSystem fs, String subPath) throws IOException {
        Objects.requireNonNull(fs, "fs must not be null");
        String norm = normalize(subPath);
        if (norm.isEmpty()) {
            return fs;
        }
        fs.mkdir(norm);
        ReadOnlyFileSystem sub = fs.sub(norm);
        if (sub instanceof WritableFileSystem wfs) {
            return wfs;
        }
        throw new IOException("Sub-filesystem at '" + norm + "' is not writable");
    }

    /**
     * Opens a local OS filesystem rooted at {@code path}, creating the directory first if writable and missing.
     *
     * @param path     local directory path
     * @param readOnly {@code true} for read-only access
     * @return local filesystem instance
     * @throws IOException if the directory cannot be created or opened
     */
    public static WritableFileSystem openLocal(Path path, boolean readOnly) throws IOException {
        Objects.requireNonNull(path, "path must not be null");
        if (!readOnly && !Files.exists(path)) {
            Files.createDirectories(path);
        }
        return new LocalFileSystem(path, readOnly);
    }

    /**
     * Opens a writable local OS filesystem rooted at {@code path}, creating the directory if missing.
     *
     * @param path local directory path
     * @return writable local filesystem instance
     * @throws IOException if the directory cannot be created or opened
     */
    public static WritableFileSystem openLocal(Path path) throws IOException {
        return openLocal(path, false);
    }

    /**
     * Creates a temporary directory on the local filesystem and returns a writable {@link LocalFileSystem} rooted at it.
     *
     * @param prefix temp directory prefix
     * @return writable local filesystem rooted at the new temp directory
     * @throws IOException if creation fails
     */
    public static WritableFileSystem openTempDirectory(String prefix) throws IOException {
        Path tempDir = Files.createTempDirectory(prefix != null ? prefix : "gocfl-temp");
        return new LocalFileSystem(tempDir, false);
    }
}
