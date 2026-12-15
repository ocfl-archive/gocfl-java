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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExtensionFileSystem Tests")
public class ExtensionFileSystemTest {

    @Nested
    @DisplayName("InMemory NIO.2 Virtual FileSystem")
    public class InMemoryFileSystemTests {

        @Test
        @DisplayName("Should read and write virtual string files")
        void testReadWriteVirtualFiles() throws IOException {
            try (ExtensionFileSystem fs = ExtensionFileSystem.inMemory()) {
                assertThat(fs.exists("test.txt")).isFalse();
                fs.writeString("test.txt", "hello ocfl");

                assertThat(fs.exists("test.txt")).isTrue();
                assertThat(fs.isDirectory("test.txt")).isFalse();
                assertThat(fs.isRegularFile("test.txt")).isTrue();
                assertThat(fs.size("test.txt")).isEqualTo("hello ocfl".getBytes(StandardCharsets.UTF_8).length);
                assertThat(fs.readString("test.txt")).isEqualTo("hello ocfl");
            }
        }

        @Test
        @DisplayName("Should handle sub-filesystems and directories")
        void testSubFileSystem() throws IOException {
            try (ExtensionFileSystem fs = ExtensionFileSystem.inMemory()) {
                ExtensionFileSystem sub = fs.subFileSystem("ext1");
                sub.writeString("config.json", "{\"extensionName\": \"ext1\"}");

                assertThat(fs.exists("ext1")).isTrue();
                assertThat(fs.isDirectory("ext1")).isTrue();
                assertThat(fs.exists("ext1/config.json")).isTrue();
                assertThat(sub.exists("config.json")).isTrue();
                assertThat(sub.readString("config.json")).isEqualTo("{\"extensionName\": \"ext1\"}");

                List<String> dirs = fs.listDirectories(".");
                assertThat(dirs).containsExactly("ext1");

                List<String> entries = fs.listEntries(".");
                assertThat(entries).containsExactly("ext1");
            }
        }

        @Test
        @DisplayName("Should read and write via Streams and Readers/Writers")
        void testStreamsAndReadersWriters() throws IOException {
            try (ExtensionFileSystem fs = ExtensionFileSystem.inMemory()) {
                try (Writer writer = fs.createWriter("data/file.txt")) {
                    writer.write("buffered content");
                }

                try (Reader reader = fs.openReader("data/file.txt")) {
                    char[] buf = new char[64];
                    int n = reader.read(buf);
                    assertThat(new String(buf, 0, n)).isEqualTo("buffered content");
                }

                try (OutputStream out = fs.createOutputStream("data/bin.dat")) {
                    out.write(new byte[]{1, 2, 3, 4});
                }

                try (InputStream in = fs.openInputStream("data/bin.dat")) {
                    byte[] bytes = in.readAllBytes();
                    assertThat(bytes).containsExactly(1, 2, 3, 4);
                }

                try (SeekableByteChannel channel = fs.openByteChannel("data/bin.dat")) {
                    assertThat(channel.size()).isEqualTo(4);
                }
            }
        }

        @Test
        @DisplayName("Should throw exception when reading non-existent file")
        void testNonExistentFileThrows() throws IOException {
            try (ExtensionFileSystem fs = ExtensionFileSystem.inMemory()) {
                assertThatThrownBy(() -> fs.readString("missing.txt"))
                        .isInstanceOf(IOException.class);
            }
        }

        @Test
        @DisplayName("Should integrate natively with java.nio.file.Path and Files")
        void testNativeNioInteroperability() throws IOException {
            try (ExtensionFileSystem fs = ExtensionFileSystem.inMemory("test-mem")) {
                Path root = fs.getRootPath();
                FileSystem nioFs = fs.getFileSystem();
                assertThat(root).isNotNull();
                assertThat(nioFs).isNotNull();

                Path file = fs.resolve("folder/sub/hello.txt");
                Files.createDirectories(file.getParent());
                Files.writeString(file, "native nio2 content", StandardCharsets.UTF_8);

                assertThat(fs.exists("folder/sub/hello.txt")).isTrue();
                assertThat(fs.readString("folder/sub/hello.txt")).isEqualTo("native nio2 content");

                try (Stream<Path> walk = fs.walk(".")) {
                    List<String> collected = walk.map(p -> p.getFileName() != null ? p.getFileName().toString() : "")
                            .filter(s -> !s.isEmpty())
                            .toList();
                    assertThat(collected).contains("folder", "sub", "hello.txt");
                }

                fs.copy("folder/sub/hello.txt", "copied.txt");
                assertThat(fs.exists("copied.txt")).isTrue();
                assertThat(fs.readString("copied.txt")).isEqualTo("native nio2 content");

                assertThat(fs.deleteIfExists("copied.txt")).isTrue();
                assertThat(fs.exists("copied.txt")).isFalse();
            }
        }
    }

    @Nested
    @DisplayName("NIO Path Virtual FileSystem")
    public class NioPathFileSystemTests {

        @Test
        @DisplayName("Should read and write files on NIO Path")
        void testNioPathFileSystem(@TempDir Path tempDir) throws IOException {
            ExtensionFileSystem fs = ExtensionFileSystem.of(tempDir);

            fs.writeString("config.json", "{\"test\": true}");
            assertThat(fs.exists("config.json")).isTrue();
            assertThat(fs.readString("config.json")).isEqualTo("{\"test\": true}");

            ExtensionFileSystem sub = fs.subFileSystem("sub-dir");
            sub.writeString("nested.txt", "nested content");

            assertThat(fs.listDirectories(".")).containsExactly("sub-dir");
            assertThat(sub.readString("nested.txt")).isEqualTo("nested content");
            assertThat(fs.list(".").size()).isEqualTo(2);
        }

        @Test
        @DisplayName("Should create from temp directory")
        void testTempDirectoryFactory() throws IOException {
            try (ExtensionFileSystem fs = ExtensionFileSystem.ofTempDirectory("gocfl-test-temp")) {
                assertThat(fs.getRootPath()).isNotNull();
                assertThat(Files.isDirectory(fs.getRootPath())).isTrue();

                fs.writeString("a.txt", "val");
                assertThat(fs.readString("a.txt")).isEqualTo("val");
            }
        }
    }
}
