package org.gocfl.ocfl.extension.io;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExtensionFileSystem Tests")
public class ExtensionFileSystemTest {

    @Nested
    @DisplayName("InMemory Virtual FileSystem")
    public class InMemoryFileSystemTests {

        @Test
        @DisplayName("Should read and write virtual string files")
        void testReadWriteVirtualFiles() throws IOException {
            ExtensionFileSystem fs = ExtensionFileSystem.inMemory();

            assertThat(fs.exists("test.txt")).isFalse();
            fs.writeString("test.txt", "hello ocfl");

            assertThat(fs.exists("test.txt")).isTrue();
            assertThat(fs.isDirectory("test.txt")).isFalse();
            assertThat(fs.readString("test.txt")).isEqualTo("hello ocfl");
        }

        @Test
        @DisplayName("Should handle sub-filesystems and directories")
        void testSubFileSystem() throws IOException {
            ExtensionFileSystem fs = ExtensionFileSystem.inMemory();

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

        @Test
        @DisplayName("Should read and write via Streams and Readers/Writers")
        void testStreamsAndReadersWriters() throws IOException {
            ExtensionFileSystem fs = ExtensionFileSystem.inMemory();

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
        }

        @Test
        @DisplayName("Should throw exception when reading non-existent file")
        void testNonExistentFileThrows() {
            ExtensionFileSystem fs = ExtensionFileSystem.inMemory();
            assertThatThrownBy(() -> fs.readString("missing.txt"))
                    .isInstanceOf(IOException.class);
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
        }
    }
}
