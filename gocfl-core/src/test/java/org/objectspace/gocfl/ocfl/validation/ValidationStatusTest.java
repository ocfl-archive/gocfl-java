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
package org.objectspace.gocfl.ocfl.validation;

import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ValidationStatus Tests")
public class ValidationStatusTest {

    @Nested
    @DisplayName("Collection and Filtering")
    public class CollectionTests {

        @Test
        @DisplayName("Should collect errors and warnings correctly")
        public void testAddAndFilter() {
            ValidationStatus status = new ValidationStatus();
            assertThat(status.isEmpty()).isTrue();
            assertThat(status.isValid()).isTrue();
            assertThat(status.hasErrors()).isFalse();
            assertThat(status.hasWarnings()).isFalse();

            ValidationError err1 = new ValidationError(ErrorCode.E001, "desc1", "ref1", OcflVersion.V1_1);
            ValidationError warn1 = new ValidationError(ErrorCode.W001, "warn1", "refw1", OcflVersion.V1_1);

            status.add(err1);
            status.add(warn1);

            assertThat(status.size()).isEqualTo(2);
            assertThat(status.isEmpty()).isFalse();
            assertThat(status.hasErrors()).isTrue();
            assertThat(status.hasWarnings()).isTrue();
            assertThat(status.isValid()).isFalse();

            assertThat(status.getErrors()).containsExactly(err1);
            assertThat(status.getWarnings()).containsExactly(warn1);
            assertThat(status.getAll()).containsExactly(err1, warn1);
        }

        @Test
        @DisplayName("Should add collection and merge other status")
        public void testAddAll() {
            ValidationStatus s1 = new ValidationStatus();
            s1.add(new ValidationError(ErrorCode.E001, "e1", "r1", OcflVersion.V1_1));

            ValidationStatus s2 = new ValidationStatus();
            s2.add(new ValidationError(ErrorCode.W001, "w1", "r1", OcflVersion.V1_1));

            s1.addAll(s2);
            assertThat(s1.size()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Compaction and Sorting")
    public class CompactionTests {

        @Test
        @DisplayName("Should deduplicate and sort errors prioritizing storage root")
        public void testCompact() {
            ValidationStatus status = new ValidationStatus();

            ValidationError objectErr1 = new ValidationError(ErrorCode.E002, "d", "r", "extra1", "object root", OcflVersion.V1_1);
            ValidationError objectErrDup = new ValidationError(ErrorCode.E002, "d", "r", "extra1", "object root", OcflVersion.V1_1);
            ValidationError objectErr2 = new ValidationError(ErrorCode.E001, "d", "r", "extra2", "object root", OcflVersion.V1_1);
            ValidationError storageRootErr = new ValidationError(ErrorCode.E069, "d", "r", "storage desc", "storage root", OcflVersion.V1_1);

            status.addAll(List.of(objectErr1, objectErrDup, objectErr2, storageRootErr));
            assertThat(status.size()).isEqualTo(4);

            status.compact();

            // After compaction: duplicate removed (4 -> 3), storage root sorted first
            assertThat(status.size()).isEqualTo(3);
            List<ValidationError> all = status.getAll();

            assertThat(all.get(0).getContext()).isEqualTo("storage root");
            assertThat(all.get(0).getCode()).isEqualTo(ErrorCode.E069);

            assertThat(all.get(1).getCode()).isEqualTo(ErrorCode.E001);
            assertThat(all.get(2).getCode()).isEqualTo(ErrorCode.E002);
        }
    }
}
