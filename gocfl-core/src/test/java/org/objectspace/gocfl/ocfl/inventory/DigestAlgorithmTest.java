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
package org.objectspace.gocfl.ocfl.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

@DisplayName("DigestAlgorithm Tests")
public class DigestAlgorithmTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Nested
    @DisplayName("Basic Properties & Lookups")
    public class PropertyTests {

        @Test
        @DisplayName("Should correctly identify supported and recommended primary algorithms")
        public void testSupportedPrimaryAlgorithms() {
            assertThat(DigestAlgorithm.SHA512.isSupportedPrimaryAlgorithm()).isTrue();
            assertThat(DigestAlgorithm.SHA512.isRecommendedPrimaryAlgorithm()).isTrue();

            assertThat(DigestAlgorithm.SHA256.isSupportedPrimaryAlgorithm()).isTrue();
            assertThat(DigestAlgorithm.SHA256.isRecommendedPrimaryAlgorithm()).isFalse();

            assertThat(DigestAlgorithm.SHA1.isSupportedPrimaryAlgorithm()).isFalse();
            assertThat(DigestAlgorithm.MD5.isSupportedPrimaryAlgorithm()).isFalse();
            assertThat(DigestAlgorithm.BLAKE2B_512.isSupportedPrimaryAlgorithm()).isFalse();
        }

        @ParameterizedTest
        @CsvSource({
                "sha512, SHA512",
                "SHA-512, SHA512",
                "sha256, SHA256",
                "SHA-256, SHA256",
                "sha1, SHA1",
                "SHA-1, SHA1",
                "md5, MD5",
                "MD5, MD5"
        })
        @DisplayName("Should resolve DigestAlgorithm from valid identifiers and names")
        public void testFromIdentifierValid(String input, DigestAlgorithm expected) {
            assertThat(DigestAlgorithm.fromIdentifier(input)).isEqualTo(expected);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "unknown", "crc32"})
        @DisplayName("Should throw IllegalArgumentException for invalid identifiers")
        public void testFromIdentifierInvalid(String input) {
            assertThatThrownBy(() -> DigestAlgorithm.fromIdentifier(input))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Checksum Calculation")
    public class ChecksumCalculationTests {

        @Test
        @DisplayName("Should calculate correct SHA-512 and SHA-256 checksums for bytes and streams")
        public void testCalculateChecksum() throws Exception {
            byte[] data = "Hello OCFL World!".getBytes(StandardCharsets.UTF_8);

            String sha512 = DigestAlgorithm.SHA512.calculateChecksum(data);
            assertThat(sha512).hasSize(128);

            String sha256 = DigestAlgorithm.SHA256.calculateChecksum(new ByteArrayInputStream(data));
            assertThat(sha256).hasSize(64);

            String md5 = DigestAlgorithm.MD5.calculateChecksum(data);
            assertThat(md5).hasSize(32);

            Path tempFile = Files.createTempFile("gocfl-test", ".txt");
            try {
                Files.write(tempFile, data);
                assertThat(DigestAlgorithm.SHA512.calculateChecksum(tempFile)).isEqualTo(sha512);
            } finally {
                Files.deleteIfExists(tempFile);
            }
        }
    }

    @Nested
    @DisplayName("JSON Serialization")
    public class JsonTests {

        @Test
        @DisplayName("Should serialize and deserialize DigestAlgorithm as identifier string")
        public void testJsonRoundtrip() throws Exception {
            String json = mapper.writeValueAsString(DigestAlgorithm.SHA512);
            assertThat(json).isEqualTo("\"sha512\"");

            DigestAlgorithm read = mapper.readValue("\"sha512\"", DigestAlgorithm.class);
            assertThat(read).isEqualTo(DigestAlgorithm.SHA512);
        }
    }
}
