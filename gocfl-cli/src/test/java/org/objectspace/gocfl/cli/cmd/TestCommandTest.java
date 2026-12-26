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
package org.objectspace.gocfl.cli.cmd;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectspace.filesystem.FileInfo;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("TestCommand Discovery and Diagnostics Tests")
public class TestCommandTest {

    @Test
    @DisplayName("Should extract expected E/W diagnostic code prefixes")
    void testExpectedFixtureCodes() {
        assertThat(TestCommand.expectedFixtureCodes("E001_E003_bad_object", 'E'))
                .containsExactly("E001", "E003");
        assertThat(TestCommand.expectedFixtureCodes("W004_uses_sha256", 'W'))
                .containsExactly("W004");
        assertThat(TestCommand.expectedFixtureCodes("minimal_uppercase_digests", 'E'))
                .isEmpty();
    }

    @Test
    @DisplayName("Should evaluate diagnostic failures for good, warn, and bad fixtures")
    void testFixtureDiagnosticFailures() {
        TestCommand.FixtureCase good = new TestCommand.FixtureCase("1.1", TestCommand.Category.GOOD, "of1", "1.1/good-objects/of1");
        assertThat(TestCommand.fixtureDiagnosticFailures(good, List.of("W004"))).isEmpty();
        assertThat(TestCommand.fixtureDiagnosticFailures(good, List.of("E001")))
                .contains("valid object reported OCFL error diagnostics");

        TestCommand.FixtureCase warn = new TestCommand.FixtureCase("1.1", TestCommand.Category.WARN, "W004_test", "1.1/warn-objects/W004_test");
        assertThat(TestCommand.fixtureDiagnosticFailures(warn, List.of("W004"))).isEmpty();
        assertThat(TestCommand.fixtureDiagnosticFailures(warn, List.of()))
                .contains("missing expected diagnostic code W004");

        TestCommand.FixtureCase bad = new TestCommand.FixtureCase("1.1", TestCommand.Category.BAD, "E001_test", "1.1/bad-objects/E001_test");
        assertThat(TestCommand.fixtureDiagnosticFailures(bad, List.of("E001"))).isEmpty();
        assertThat(TestCommand.fixtureDiagnosticFailures(bad, List.of()))
                .contains("missing expected diagnostic code E001");
    }

    @Test
    @DisplayName("Should reject empty or non-contiguous content fixture versions")
    void testContentFixtureVersionsValidation() {
        FileInfo v2 = new FileInfo("v2", 0, true, null);
        FileInfo v1 = new FileInfo("v1", 0, true, null);
        FileInfo v3 = new FileInfo("v3", 0, true, null);
        FileInfo notes = new FileInfo("README.md", 10, false, null);

        assertThat(TestCommand.contentFixtureVersions(List.of(v2, notes, v1)))
                .containsExactly("v1", "v2");
        assertThatThrownBy(() -> TestCommand.contentFixtureVersions(List.of(notes)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No vN version directories");
        assertThatThrownBy(() -> TestCommand.contentFixtureVersions(List.of(v1, v3)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("continuous");
    }

    @Test
    @DisplayName("Should discover fixtures inside GitHub archive wrapper directory and handle URI hints")
    void testDiscoverWrapperAndUriHint(@TempDir Path tempDir) throws Exception {
        Path wrapper = tempDir.resolve("fixtures-1.1.1");
        Files.createDirectories(wrapper.resolve("1.1/good-objects/of1"));
        Files.createDirectories(wrapper.resolve("1.0/bad-objects/E001_missing_declaration"));

        try (ReadOnlyFileSystem fs = FileSystemUtils.openLocal(tempDir, true)) {
            TestCommand.FixturePlan plan = TestCommand.discoverPlan(fs, "vfs:/archive/fixtures");
            assertThat(plan.rootPath()).isEqualTo("fixtures-1.1.1");
            assertThat(plan.validation()).hasSize(2);
            assertThat(plan.validation().get(0).label()).isEqualTo("1.0/bad/E001_missing_declaration");
            assertThat(plan.validation().get(1).label()).isEqualTo("1.1/good/of1");
        }
    }
}
