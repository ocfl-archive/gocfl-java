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

import static org.assertj.core.api.Assertions.*;

@DisplayName("VersionNumber Tests")
public class VersionNumberTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Nested
    @DisplayName("Creation & Parsing")
    public class CreationTests {

        @ParameterizedTest
        @CsvSource({
                "v1, 1, -1, false",
                "v2, 2, -1, false",
                "v10, 10, -1, false",
                "v01, 1, 1, true",
                "v001, 1, 2, true",
                "v0002, 2, 3, true",
                "latest, 0, -1, false"
        })
        @DisplayName("Should correctly parse valid version number formats")
        public void testParseValid(String text, int expectedNumber, int expectedPadding, boolean isPadded) {
            VersionNumber vn = VersionNumber.from(text);
            assertThat(vn.number()).isEqualTo(expectedNumber);
            assertThat(vn.paddingLength()).isEqualTo(expectedPadding);
            assertThat(vn.isPadded()).isEqualTo(isPadded);
            assertThat(vn.text()).isEqualTo(text);
            assertThat(vn.toString()).isEqualTo(text);
        }

        @Test
        @DisplayName("Should factory create unpadded and padded versions")
        public void testFactoryCreation() {
            VersionNumber v1 = VersionNumber.of(1);
            assertThat(v1.text()).isEqualTo("v1");
            assertThat(v1.paddingLength()).isEqualTo(-1);

            VersionNumber v001 = VersionNumber.of(1, 2);
            assertThat(v001.text()).isEqualTo("v001");
            assertThat(v001.paddingLength()).isEqualTo(2);

            VersionNumber latest = VersionNumber.ofLatest();
            assertThat(latest.isLatest()).isTrue();
            assertThat(latest.isValid()).isFalse();
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, -10})
        @DisplayName("Should throw IllegalArgumentException for non-positive version numbers")
        public void testInvalidNumber(int number) {
            assertThatThrownBy(() -> VersionNumber.of(number))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Next Version & Sequence")
    public class SequenceTests {

        @Test
        @DisplayName("Should generate correct next sequential version preserving padding")
        public void testNextVersion() {
            VersionNumber v1 = VersionNumber.of(1);
            VersionNumber v2 = v1.next();
            assertThat(v2.text()).isEqualTo("v2");
            assertThat(v2.number()).isEqualTo(2);

            VersionNumber v001 = VersionNumber.from("v001");
            VersionNumber v002 = v001.next();
            assertThat(v002.text()).isEqualTo("v002");
            assertThat(v002.number()).isEqualTo(2);
            assertThat(v002.paddingLength()).isEqualTo(2);

            VersionNumber nextCustom = v1.next(3);
            assertThat(nextCustom.text()).isEqualTo("v0002");
        }

        @Test
        @DisplayName("Should correctly compare version numbers")
        public void testComparisons() {
            VersionNumber v1 = VersionNumber.of(1);
            VersionNumber v2 = VersionNumber.of(2);
            VersionNumber v001 = VersionNumber.of(1, 2);

            assertThat(v1.isLessThan(v2)).isTrue();
            assertThat(v2.isGreaterThan(v1)).isTrue();
            assertThat(v1.compareTo(v001)).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("JSON Serialization")
    public class JsonTests {

        @Test
        @DisplayName("Should serialize to and deserialize from JSON string")
        public void testJsonRoundtrip() throws Exception {
            VersionNumber v0002 = VersionNumber.of(2, 3);
            String json = mapper.writeValueAsString(v0002);
            assertThat(json).isEqualTo("\"v0002\"");

            VersionNumber deserialized = mapper.readValue("\"v0002\"", VersionNumber.class);
            assertThat(deserialized).isEqualTo(v0002);
        }
    }
}
