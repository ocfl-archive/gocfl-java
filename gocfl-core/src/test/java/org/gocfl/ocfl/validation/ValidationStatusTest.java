package org.gocfl.ocfl.validation;

import org.gocfl.ocfl.version.OcflVersion;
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
        @DisplayName("Should support Status alias subclass and static factory")
        public void testStatusAlias() {
            Status status = Status.newStatus();
            ValidationError warn = new ValidationError(ErrorCode.W001, "warn", "ref", OcflVersion.V1_1);
            status.add(warn);

            assertThat(status.isValid()).isTrue(); // only warning, still valid
            assertThat(status.hasWarnings()).isTrue();
            assertThat(status.hasErrors()).isFalse();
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
