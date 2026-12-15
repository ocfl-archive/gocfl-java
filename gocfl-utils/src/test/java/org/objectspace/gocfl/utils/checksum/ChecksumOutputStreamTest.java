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
package org.objectspace.gocfl.utils.checksum;

import org.objectspace.gocfl.utils.concurrentwriter.ConcurrentOutputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ChecksumOutputStream and Digest Tests")
public class ChecksumOutputStreamTest {

    private static final String TEST_PHRASE = "The quick brown fox jumps over the lazy dog";
    // Standard test vectors for "The quick brown fox jumps over the lazy dog"
    private static final String MD5_EXPECTED = "9e107d9d372bb6826bd81d3542a419d6";
    private static final String SHA1_EXPECTED = "2fd4e1c67a2d28fced849ee1bb76e7391b93eb12";
    private static final String SHA256_EXPECTED = "d7a8fbb307d7809469ca9abcb0082e4f8d5651e46d3cdb762d02d0bf37c9e592";
    private static final String SHA512_EXPECTED = "07e547d9586f6a73f73fbac0435ed76951218fb7d0c8d788a309d785436bbb642e93a252a954f23912547d1e8a3b5ed6e1bfd7097821233fa0538f3db854fee6";

    @Nested
    @DisplayName("Concurrent Multi-Hash Streaming")
    public class MultiHashTests {

        @Test
        @DisplayName("Should compute multiple cryptographic digests and size in parallel")
        public void testConcurrentMultiHash() throws IOException {
            ByteArrayOutputStream directOut = new ByteArrayOutputStream();
            List<DigestAlgorithm> algorithms = List.of(
                    DigestAlgorithm.MD5,
                    DigestAlgorithm.SHA1,
                    DigestAlgorithm.SHA256,
                    DigestAlgorithm.SHA512,
                    DigestAlgorithm.SIZE
            );

            ChecksumOutputStream cos = ChecksumOutputStream.of(algorithms, directOut);
            try {
                cos.write(TEST_PHRASE.getBytes(StandardCharsets.UTF_8));
            } finally {
                cos.close();
            }

            assertThat(directOut.toString(StandardCharsets.UTF_8)).isEqualTo(TEST_PHRASE);

            Map<DigestAlgorithm, String> results = cos.getChecksums();
            assertThat(results).containsEntry(DigestAlgorithm.MD5, MD5_EXPECTED);
            assertThat(results).containsEntry(DigestAlgorithm.SHA1, SHA1_EXPECTED);
            assertThat(results).containsEntry(DigestAlgorithm.SHA256, SHA256_EXPECTED);
            assertThat(results).containsEntry(DigestAlgorithm.SHA512, SHA512_EXPECTED);
            assertThat(results).containsEntry(DigestAlgorithm.SIZE, String.valueOf(TEST_PHRASE.length()));

            assertThat(cos.getChecksum(DigestAlgorithm.SHA256)).isEqualTo(SHA256_EXPECTED);
            assertThat(cos.getChecksum("sha512")).isEqualTo(SHA512_EXPECTED);
        }

        @Test
        @DisplayName("Should de-duplicate requested algorithms gracefully")
        public void testAlgorithmDeduplication() throws IOException {
            List<DigestAlgorithm> algorithms = List.of(
                    DigestAlgorithm.SHA256,
                    DigestAlgorithm.SHA256,
                    DigestAlgorithm.MD5,
                    DigestAlgorithm.SHA256
            );

            try (ChecksumOutputStream cos = ChecksumOutputStream.of(algorithms)) {
                cos.write(TEST_PHRASE.getBytes(StandardCharsets.UTF_8));
                cos.close();

                Map<DigestAlgorithm, String> results = cos.getChecksums();
                assertThat(results).hasSize(2);
                assertThat(results.get(DigestAlgorithm.SHA256)).isEqualTo(SHA256_EXPECTED);
                assertThat(results.get(DigestAlgorithm.MD5)).isEqualTo(MD5_EXPECTED);
            }
        }

        @Test
        @DisplayName("Should reject queries for unconfigured algorithms")
        public void testUnconfiguredAlgorithm() throws IOException {
            try (ChecksumOutputStream cos = ChecksumOutputStream.of(List.of(DigestAlgorithm.SHA256))) {
                cos.write("data".getBytes(StandardCharsets.UTF_8));
                cos.close();

                assertThatThrownBy(() -> cos.getChecksum(DigestAlgorithm.MD5))
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("not configured");
            }
        }
    }

    @Nested
    @DisplayName("ChecksumHelper Utility Tests")
    public class ChecksumHelperTests {

        @Test
        @DisplayName("Should compute single digests for InputStream, byte[] and String")
        public void testSingleChecksums() throws IOException {
            ByteArrayInputStream in = new ByteArrayInputStream(TEST_PHRASE.getBytes(StandardCharsets.UTF_8));

            assertThat(ChecksumHelper.checksum(in, DigestAlgorithm.SHA256)).isEqualTo(SHA256_EXPECTED);
            assertThat(ChecksumHelper.checksumBytes(TEST_PHRASE.getBytes(StandardCharsets.UTF_8), DigestAlgorithm.SHA256)).isEqualTo(SHA256_EXPECTED);
            assertThat(ChecksumHelper.checksumString(TEST_PHRASE, DigestAlgorithm.SHA256)).isEqualTo(SHA256_EXPECTED);
            assertThat(ChecksumHelper.checksumString(TEST_PHRASE, DigestAlgorithm.MD5)).isEqualTo(MD5_EXPECTED);
            assertThat(ChecksumHelper.checksumString(TEST_PHRASE, DigestAlgorithm.SIZE)).isEqualTo(String.valueOf(TEST_PHRASE.length()));
        }

        @Test
        @DisplayName("Should perform constant-time verification correctly")
        public void testVerify() throws IOException {
            ByteArrayInputStream in = new ByteArrayInputStream(TEST_PHRASE.getBytes(StandardCharsets.UTF_8));

            // Positive matches
            assertThat(ChecksumHelper.verify(in, DigestAlgorithm.SHA256, SHA256_EXPECTED)).isTrue();
            assertThat(ChecksumHelper.verifyBytes(TEST_PHRASE.getBytes(StandardCharsets.UTF_8), DigestAlgorithm.MD5, MD5_EXPECTED.toUpperCase())).isTrue();
            assertThat(ChecksumHelper.verifyString(TEST_PHRASE, DigestAlgorithm.SHA1, SHA1_EXPECTED)).isTrue();

            // Negative matches
            assertThat(ChecksumHelper.verifyString(TEST_PHRASE, DigestAlgorithm.SHA256, "wrong_hash")).isFalse();
            assertThat(ChecksumHelper.verifyString(TEST_PHRASE, DigestAlgorithm.SHA256, null)).isFalse();
        }

        @Test
        @DisplayName("Should copy stream while computing checksums via ChecksumHelper.copy()")
        public void testCopyHelper() throws IOException {
            ByteArrayInputStream src = new ByteArrayInputStream(TEST_PHRASE.getBytes(StandardCharsets.UTF_8));
            ByteArrayOutputStream dst = new ByteArrayOutputStream();

            Map<DigestAlgorithm, String> results = ChecksumHelper.copy(
                    List.of(DigestAlgorithm.SHA256, DigestAlgorithm.MD5),
                    src,
                    dst
            );

            assertThat(dst.toString(StandardCharsets.UTF_8)).isEqualTo(TEST_PHRASE);
            assertThat(results).containsEntry(DigestAlgorithm.SHA256, SHA256_EXPECTED);
            assertThat(results).containsEntry(DigestAlgorithm.MD5, MD5_EXPECTED);
        }
    }

    @Nested
    @DisplayName("DigestRegistry & Custom Algorithms")
    public class DigestRegistryTests {

        @Test
        @DisplayName("Should allow registering and computing custom algorithm")
        public void testCustomAlgorithmRegistration() throws IOException {
            // Register a custom dummy algorithm (e.g. uppercase MD5 alias)
            DigestRegistry.register("custom-md5", () -> {
                try {
                    return MessageDigest.getInstance("MD5");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            assertThat(DigestRegistry.isAvailable("custom-md5")).isTrue();

            WriterRunnerChecksum runner = new WriterRunnerChecksum("custom-md5");
            try (ConcurrentOutputStream cos = ConcurrentOutputStream.of(List.of(runner))) {
                cos.write(TEST_PHRASE.getBytes(StandardCharsets.UTF_8));
            }

            assertThat(runner.getDigestHex()).isEqualTo(MD5_EXPECTED);
        }
    }

    @Nested
    @DisplayName("Character-based ChecksumWriter Tests")
    public class ChecksumWriterTests {

        @Test
        @DisplayName("Should compute checksums over character stream")
        public void testChecksumWriter() throws IOException {
            ChecksumOutputStream cos = ChecksumOutputStream.of(List.of(DigestAlgorithm.SHA256, DigestAlgorithm.MD5));
            try (ChecksumWriter cw = new ChecksumWriter(cos)) {
                cw.write(TEST_PHRASE);
            }

            assertThat(cos.getChecksum(DigestAlgorithm.SHA256)).isEqualTo(SHA256_EXPECTED);
            assertThat(cos.getChecksum(DigestAlgorithm.MD5)).isEqualTo(MD5_EXPECTED);
        }
    }
}
