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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FileSystemUtils Tests")
public class FileSystemUtilsTest {

    @Nested
    @DisplayName("MemoryFileSystem Utility Operations")
    public class MemoryFileSystemTests {

        @Test
        @DisplayName("Should read and write string files")
        void testReadWriteFiles() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                assertThat(FileSystemUtils.exists(fs, "test.txt")).isFalse();
                FileSystemUtils.writeString(fs, "test.txt", "hello ocfl");

                assertThat(FileSystemUtils.exists(fs, "test.txt")).isTrue();
                assertThat(FileSystemUtils.isDirectory(fs, "test.txt")).isFalse();
                assertThat(FileSystemUtils.isRegularFile(fs, "test.txt")).isTrue();
                assertThat(FileSystemUtils.size(fs, "test.txt")).isEqualTo("hello ocfl".getBytes(StandardCharsets.UTF_8).length);
                assertThat(FileSystemUtils.readString(fs, "test.txt")).isEqualTo("hello ocfl");
            }
        }

        @Test
        @DisplayName("Should handle sub-filesystems and directories")
        void testSubFileSystem() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                WritableFileSystem sub = FileSystemUtils.subWrite(fs, "ext1");
                FileSystemUtils.writeString(sub, "config.json", "{\"extensionName\": \"ext1\"}");

                assertThat(FileSystemUtils.exists(fs, "ext1")).isTrue();
                assertThat(FileSystemUtils.isDirectory(fs, "ext1")).isTrue();
                assertThat(FileSystemUtils.exists(fs, "ext1/config.json")).isTrue();
                assertThat(FileSystemUtils.exists(sub, "config.json")).isTrue();
                assertThat(FileSystemUtils.readString(sub, "config.json")).isEqualTo("{\"extensionName\": \"ext1\"}");

                List<String> dirs = FileSystemUtils.listDirectories(fs, ".");
                assertThat(dirs).containsExactly("ext1");

                List<String> entries = FileSystemUtils.listEntries(fs, ".");
                assertThat(entries).containsExactly("ext1");
            }
        }

        @Test
        @DisplayName("Should read and write via Streams and Readers/Writers")
        void testStreamsAndReadersWriters() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                try (Writer writer = FileSystemUtils.createWriter(fs, "data/file.txt")) {
                    writer.write("buffered content");
                }

                try (Reader reader = FileSystemUtils.openReader(fs, "data/file.txt")) {
                    char[] buf = new char[64];
                    int n = reader.read(buf);
                    assertThat(new String(buf, 0, n)).isEqualTo("buffered content");
                }

                try (OutputStream out = FileSystemUtils.createOutputStream(fs, "data/bin.dat")) {
                    out.write(new byte[]{1, 2, 3, 4});
                }

                try (InputStream in = FileSystemUtils.openInputStream(fs, "data/bin.dat")) {
                    byte[] bytes = in.readAllBytes();
                    assertThat(bytes).containsExactly(1, 2, 3, 4);
                }
            }
        }

        @Test
        @DisplayName("Should throw exception when reading non-existent file")
        void testNonExistentFileThrows() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                assertThatThrownBy(() -> FileSystemUtils.readString(fs, "missing.txt"))
                        .isInstanceOf(IOException.class);
            }
        }

        @Test
        @DisplayName("Should walk, copy, and delete files")
        void testWalkCopyDelete() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                FileSystemUtils.writeString(fs, "folder/sub/hello.txt", "hello walk");

                List<String> collected = FileSystemUtils.walk(fs, ".");
                assertThat(collected).contains("folder", "folder/sub", "folder/sub/hello.txt");

                List<String> filesOnly = FileSystemUtils.walkFiles(fs, ".");
                assertThat(filesOnly).containsExactly("folder/sub/hello.txt");

                FileSystemUtils.copy(fs, "folder/sub/hello.txt", "copied.txt");
                assertThat(FileSystemUtils.exists(fs, "copied.txt")).isTrue();
                assertThat(FileSystemUtils.readString(fs, "copied.txt")).isEqualTo("hello walk");

                assertThat(FileSystemUtils.deleteIfExists(fs, "copied.txt")).isTrue();
                assertThat(FileSystemUtils.exists(fs, "copied.txt")).isFalse();
            }
        }
    }

    @Nested
    @DisplayName("LocalFileSystem Utility Operations")
    public class LocalFileSystemTests {

        @Test
        @DisplayName("Should read and write files on local directory")
        void testLocalFileSystem(@TempDir Path tempDir) throws IOException {
            WritableFileSystem fs = FileSystemUtils.openLocal(tempDir);

            FileSystemUtils.writeString(fs, "config.json", "{\"test\": true}");
            assertThat(FileSystemUtils.exists(fs, "config.json")).isTrue();
            assertThat(FileSystemUtils.readString(fs, "config.json")).isEqualTo("{\"test\": true}");

            WritableFileSystem sub = FileSystemUtils.subWrite(fs, "sub-dir");
            FileSystemUtils.writeString(sub, "nested.txt", "nested content");

            assertThat(FileSystemUtils.listDirectories(fs, ".")).containsExactly("sub-dir");
            assertThat(FileSystemUtils.readString(sub, "nested.txt")).isEqualTo("nested content");
            assertThat(FileSystemUtils.list(fs, ".").size()).isEqualTo(2);
        }

        @Test
        @DisplayName("Should create from temp directory")
        void testTempDirectoryFactory() throws IOException {
            Path temp = Files.createTempDirectory("gocfl-test-temp");
            WritableFileSystem fs = FileSystemUtils.openLocal(temp);
            try {
                FileSystemUtils.writeString(fs, "a.txt", "val");
                assertThat(FileSystemUtils.readString(fs, "a.txt")).isEqualTo("val");
            } finally {
                fs.close();
                Files.deleteIfExists(temp.resolve("a.txt"));
                Files.deleteIfExists(temp);
            }
        }
    }
}
