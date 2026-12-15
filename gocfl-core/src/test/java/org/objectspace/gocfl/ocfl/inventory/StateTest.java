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

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

@DisplayName("State Tests")
public class StateTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Nested
    @DisplayName("File Operations")
    public class OperationTests {

        @Test
        @DisplayName("Should add, rename, copy and delete logical files")
        public void testFileMutations() {
            State state = State.create();
            assertThat(state.isEmpty()).isTrue();

            // Add file
            boolean added = state.addFile("folder/doc1.pdf", "abc123digest");
            assertThat(added).isTrue();
            assertThat(state.isEmpty()).isFalse();
            assertThat(state.getDigest("folder/doc1.pdf")).isEqualTo("abc123digest");
            assertThat(state.getFiles("abc123digest")).containsExactly("folder/doc1.pdf");

            // Duplicate add returns false
            assertThat(state.addFile("folder/doc1.pdf", "abc123digest")).isFalse();

            // Copy file to another logical path
            boolean copied = state.copyFile("folder/doc1.pdf", "folder/doc1_copy.pdf");
            assertThat(copied).isTrue();
            assertThat(state.getFiles("abc123digest")).containsExactly("folder/doc1.pdf", "folder/doc1_copy.pdf");

            // Rename file
            boolean renamed = state.renameFile("folder/doc1.pdf", "archive/doc1.pdf");
            assertThat(renamed).isTrue();
            assertThat(state.getDigest("folder/doc1.pdf")).isNull();
            assertThat(state.getDigest("archive/doc1.pdf")).isEqualTo("abc123digest");

            // Delete file
            boolean deleted = state.deleteFile("archive/doc1.pdf");
            assertThat(deleted).isTrue();
            assertThat(state.getDigest("archive/doc1.pdf")).isNull();
            assertThat(state.getFiles("abc123digest")).containsExactly("folder/doc1_copy.pdf");
        }

        @Test
        @DisplayName("Should perform echoDelete for folder synchronization")
        public void testEchoDelete() {
            State state = State.create();
            state.addFile("data/file1.txt", "digest1");
            state.addFile("data/file2.txt", "digest2");
            state.addFile("other/file3.txt", "digest3");

            // Only file1 still exists in data/
            boolean modified = state.echoDelete(List.of("data/file1.txt"), "data/");
            assertThat(modified).isTrue();
            assertThat(state.getDigest("data/file2.txt")).isNull();
            assertThat(state.getDigest("data/file1.txt")).isEqualTo("digest1");
            assertThat(state.getDigest("other/file3.txt")).isEqualTo("digest3");
        }
    }

    @Nested
    @DisplayName("Validation Rules")
    public class ValidationTests {

        @Test
        @DisplayName("Should detect invalid paths starting or ending with slashes (E100) or containing dot segments (E101)")
        public void testInvalidPaths() {
            State state = State.create();
            state.addFile("/leading/slash.txt", "digest1");
            state.addFile("dot/../segment.txt", "digest1");

            ValidationStatus status = new ValidationStatus();
            state.validate(VersionNumber.V1, Set.of("digest1"), status);

            assertThat(status.isValid()).isFalse();
            assertThat(status.hasCode(ErrorCode.E100) || status.hasCode(ErrorCode.E053)).isTrue();
            assertThat(status.hasCode(ErrorCode.E101) || status.hasCode(ErrorCode.E052)).isTrue();
        }

        @Test
        @DisplayName("Should error when state digest is not in manifest (E050)")
        public void testDigestNotInManifest() {
            State state = State.create();
            state.addFile("doc.txt", "missing_digest");

            ValidationStatus status = new ValidationStatus();
            state.validate(VersionNumber.V1, Set.of("other_digest"), status);

            assertThat(status.hasCode(ErrorCode.E050)).isTrue();
        }
    }

    @Nested
    @DisplayName("JSON Serialization")
    public class JsonTests {

        @Test
        @DisplayName("Should serialize and deserialize state map")
        public void testJsonRoundtrip() throws Exception {
            State state = State.create();
            state.addFile("folder/file1.txt", "hash1");
            state.addFile("folder/file2.txt", "hash1");

            String json = mapper.writeValueAsString(state);
            assertThat(json).contains("\"hash1\":[\"folder/file1.txt\",\"folder/file2.txt\"]");

            State deserialized = mapper.readValue(json, State.class);
            assertThat(deserialized.getMap()).isEqualTo(state.getMap());
        }
    }
}
