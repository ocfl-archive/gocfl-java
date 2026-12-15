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
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("User Tests")
public class UserTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Nested
    @DisplayName("Validation Rules")
    public class ValidationTests {

        @Test
        @DisplayName("Should pass validation for valid user with name and mailto address")
        public void testValidUser() {
            User user = User.of("Jane Doe", "mailto:jane@example.com");
            ValidationStatus status = new ValidationStatus();
            user.validate(VersionNumber.V1, status);

            assertThat(status.isValid()).isTrue();
            assertThat(status.getErrors()).isEmpty();
            assertThat(status.getWarnings()).isEmpty();
        }

        @Test
        @DisplayName("Should warn when user address is missing (W008)")
        public void testMissingAddress() {
            User user = User.of("Jane Doe", "");
            ValidationStatus status = new ValidationStatus();
            user.validate(VersionNumber.V1, status);

            assertThat(status.isValid()).isTrue();
            assertThat(status.hasCode(ErrorCode.W008)).isTrue();
        }

        @Test
        @DisplayName("Should error when user name is missing but address present (E054)")
        public void testMissingName() {
            User user = User.of("", "mailto:jane@example.com");
            ValidationStatus status = new ValidationStatus();
            user.validate(VersionNumber.V1, status);

            assertThat(status.isValid()).isFalse();
            assertThat(status.hasCode(ErrorCode.E054)).isTrue();
        }

        @Test
        @DisplayName("Should warn when user address is not a valid URI (W009)")
        public void testInvalidAddressUri() {
            User user = User.of("Jane Doe", "invalid-plain-text-address");
            ValidationStatus status = new ValidationStatus();
            user.validate(VersionNumber.V1, status);

            assertThat(status.hasCode(ErrorCode.W009)).isTrue();
        }
    }

    @Nested
    @DisplayName("JSON Serialization")
    public class JsonTests {

        @Test
        @DisplayName("Should serialize and deserialize User object")
        public void testJsonRoundtrip() throws Exception {
            User user = User.of("Alice Smith", "https://orcid.org/0000-0002-1825-0097");
            String json = mapper.writeValueAsString(user);

            assertThat(json).contains("\"name\":\"Alice Smith\"");
            assertThat(json).contains("\"address\":\"https://orcid.org/0000-0002-1825-0097\"");

            User deserialized = mapper.readValue(json, User.class);
            assertThat(deserialized.getName()).isEqualTo(user.getName());
            assertThat(deserialized.getAddress()).isEqualTo(user.getAddress());
        }
    }
}
