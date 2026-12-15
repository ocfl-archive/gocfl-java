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
package org.objectspace.gocfl.utils.concurrentwriter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ConcurrentOutputStream Tests")
public class ConcurrentOutputStreamTest {

    private static class MockRunner implements WriterRunner {
        private final String name;
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        private final boolean shouldPanic;
        private final AtomicBoolean finished = new AtomicBoolean(false);

        MockRunner(String name) {
            this(name, false);
        }

        MockRunner(String name, boolean shouldPanic) {
            this.name = name;
            this.shouldPanic = shouldPanic;
        }

        @Override
        public void run(InputStream input) throws Exception {
            try {
                if (shouldPanic) {
                    throw new RuntimeException("Intentional failure in runner " + name);
                }
                input.transferTo(buffer);
            } finally {
                finished.set(true);
            }
        }

        @Override
        public String getName() {
            return name;
        }

        public String getContent() {
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }

    @Nested
    @DisplayName("Basic Multiplexing & Fan-Out")
    public class BasicFanOutTests {

        @Test
        @DisplayName("Should duplicate data to all runners and direct output streams")
        public void testBasicFanOut() throws IOException {
            MockRunner runner1 = new MockRunner("runner1");
            MockRunner runner2 = new MockRunner("runner2");
            ByteArrayOutputStream directOut = new ByteArrayOutputStream();

            byte[] data = "Hello, Concurrent Java 21 World!".getBytes(StandardCharsets.UTF_8);

            try (ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(runner1, runner2), directOut)) {
                cos.write(data);
                cos.flush();
            }

            assertThat(runner1.getContent()).isEqualTo("Hello, Concurrent Java 21 World!");
            assertThat(runner2.getContent()).isEqualTo("Hello, Concurrent Java 21 World!");
            assertThat(directOut.toString(StandardCharsets.UTF_8)).isEqualTo("Hello, Concurrent Java 21 World!");
        }

        @Test
        @DisplayName("Should support multiple write chunks and single byte writes")
        public void testChunkedWrites() throws IOException {
            MockRunner runner = new MockRunner("chunkRunner");
            ByteArrayOutputStream direct = new ByteArrayOutputStream();

            try (ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(runner), direct)) {
                cos.write('A');
                cos.write("BCD".getBytes(StandardCharsets.UTF_8));
                cos.write("EFGHIJKLMNOPQRSTUVWXYZ".getBytes(StandardCharsets.UTF_8), 0, 3); // "EFG"
            }

            assertThat(runner.getContent()).isEqualTo("ABCDEFG");
            assertThat(direct.toString(StandardCharsets.UTF_8)).isEqualTo("ABCDEFG");
        }

        @Test
        @DisplayName("Should handle duplicate runner names without collision")
        public void testDuplicateRunnerNames() throws IOException {
            MockRunner runner1 = new MockRunner("same_name");
            MockRunner runner2 = new MockRunner("same_name");

            byte[] data = "Testing duplicate names".getBytes(StandardCharsets.UTF_8);

            try (ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(runner1, runner2))) {
                cos.write(data);
            }

            assertThat(runner1.getContent()).isEqualTo("Testing duplicate names");
            assertThat(runner2.getContent()).isEqualTo("Testing duplicate names");
        }
    }

    @Nested
    @DisplayName("Resilience & Error Recovery")
    public class ErrorHandlingTests {

        @Test
        @DisplayName("Should capture runner exceptions and aggregate them on close()")
        public void testRunnerExceptionHandling() throws IOException {
            MockRunner healthy = new MockRunner("healthy");
            MockRunner panicky = new MockRunner("panicky", true);

            ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(healthy, panicky));
            cos.write("Data before failure".getBytes(StandardCharsets.UTF_8));

            assertThatThrownBy(cos::close)
                    .isInstanceOf(ConcurrentStreamException.class)
                    .hasMessageContaining("panicky")
                    .hasMessageContaining("Intentional failure");
        }

        @Test
        @DisplayName("Should reject writes after stream has been closed")
        public void testWriteAfterClose() throws IOException {
            MockRunner runner = new MockRunner("runner");
            ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(runner));
            cos.close();

            assertThatThrownBy(() -> cos.write("Late data".getBytes(StandardCharsets.UTF_8)))
                    .isInstanceOf(IOException.class)
                    .hasMessageContaining("closed");
        }

        @Test
        @DisplayName("Should allow multiple idempotent close calls without throwing extra exceptions")
        public void testIdempotentClose() throws IOException {
            MockRunner runner = new MockRunner("runner");
            ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(runner));
            cos.write("Data".getBytes(StandardCharsets.UTF_8));
            cos.close();
            // Second close should be safe
            cos.close();
            assertThat(cos.isClosed()).isTrue();
        }
    }

    @Nested
    @DisplayName("GenericCopyRunner Tests")
    public class GenericCopyRunnerTests {

        @Test
        @DisplayName("Should stream data to destination OutputStream via GenericCopyRunner")
        public void testGenericCopyRunner() throws IOException {
            ByteArrayOutputStream dest = new ByteArrayOutputStream();
            GenericCopyRunner copyRunner = new GenericCopyRunner(dest, "copyTarget");

            assertThat(copyRunner.getName()).isEqualTo("copyTarget");
            assertThat(copyRunner.getTarget()).isSameAs(dest);

            byte[] testPayload = "Payload streamed via GenericCopyRunner".getBytes(StandardCharsets.UTF_8);

            try (ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(copyRunner))) {
                cos.write(testPayload);
            }

            assertThat(dest.toString(StandardCharsets.UTF_8)).isEqualTo("Payload streamed via GenericCopyRunner");
            assertThat(copyRunner.getError()).isNull();
        }
    }

    @Nested
    @DisplayName("Character-based ConcurrentWriter Tests")
    public class ConcurrentWriterTests {

        @Test
        @DisplayName("Should multiplex character stream writes via ConcurrentWriter")
        public void testConcurrentWriter() throws IOException {
            MockRunner runner = new MockRunner("charRunner");
            ByteArrayOutputStream direct = new ByteArrayOutputStream();

            ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(runner), direct);
            try (ConcurrentWriter cw = new ConcurrentWriter(cos)) {
                cw.write("Hello from Character Writer! 🚀");
            }

            assertThat(runner.getContent()).isEqualTo("Hello from Character Writer! 🚀");
            assertThat(direct.toString(StandardCharsets.UTF_8)).isEqualTo("Hello from Character Writer! 🚀");
        }
    }
}
