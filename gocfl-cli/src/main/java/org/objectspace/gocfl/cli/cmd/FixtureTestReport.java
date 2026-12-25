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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Generates structured Markdown reports for OCFL fixture test runs,
 * mirroring {@code ../gocfl-cli/gocfl/cmd/test/report.go}.
 */
final class FixtureTestReport {

    private static final DateTimeFormatter UTC_RFC3339 =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC);

    record ReportMeta(
            Instant generatedAt,
            String source,
            String sourceType,
            String platform,
            String javaVersion,
            String filter,
            boolean skipContent,
            boolean windowsWarn
    ) {
    }

    record Result(
            String kind,
            String version,
            String category,
            String name,
            String label,
            String status,
            List<String> diagnostics,
            String detail
    ) {
    }

    private static final class GroupCounts {
        int passed;
        int failed;
        int skipped;
    }

    private FixtureTestReport() {
    }

    static void writeMarkdownReport(Path reportPath, ReportMeta meta, List<Result> results, int passed, int failed, int skipped)
            throws IOException {
        String content = formatMarkdownReport(meta, results, passed, failed, skipped);
        if (reportPath.getParent() != null && !Files.exists(reportPath.getParent())) {
            Files.createDirectories(reportPath.getParent());
        }
        Files.writeString(reportPath, content, StandardCharsets.UTF_8);
    }

    static String formatMarkdownReport(ReportMeta meta, List<Result> results, int passed, int failed, int skipped) {
        StringBuilder b = new StringBuilder();
        String overall = failed > 0 ? "FAIL" : "PASS";

        b.append("# OCFL Fixture Test Report\n\n");
        b.append("## Overview\n\n");
        b.append("| Property | Value |\n");
        b.append("| --- | --- |\n");
        b.append("| Overall status | **").append(overall).append("** |\n");
        b.append("| Generated (UTC) | `").append(UTC_RFC3339.format(meta.generatedAt())).append("` |\n");
        b.append("| Source | `").append(escapeMarkdownCell(meta.source())).append("` |\n");
        b.append("| Source type | `").append(escapeMarkdownCell(meta.sourceType())).append("` |\n");
        b.append("| Platform | `").append(escapeMarkdownCell(meta.platform())).append("` |\n");
        b.append("| Java version | `").append(escapeMarkdownCell(meta.javaVersion())).append("` |\n");
        b.append("| Content tests | ").append(meta.skipContent() ? "skipped" : "enabled").append(" |\n");
        if (meta.filter() != null && !meta.filter().isBlank()) {
            b.append("| Filter | `").append(escapeMarkdownCell(meta.filter())).append("` |\n");
        }
        b.append("\n");

        if (meta.windowsWarn()) {
            b.append("> **Note:** Tests ran against a local Windows directory. If fixtures were checked out with Git `core.autocrlf=true`, text file checksum mismatches may occur. For byte-exact reference runs, use Linux/WSL with `core.autocrlf=false` or a GitHub `.zip` archive.\n\n");
        }

        b.append("## Summary\n\n");
        b.append("| Total | Passed | Failed | Skipped |\n");
        b.append("| ---: | ---: | ---: | ---: |\n");
        b.append("| ").append(passed + failed + skipped)
                .append(" | ").append(passed)
                .append(" | ").append(failed)
                .append(" | ").append(skipped)
                .append(" |\n\n");

        Map<String, GroupCounts> groups = new TreeMap<>();
        for (Result r : results) {
            String key;
            if ("validation".equals(r.kind())) {
                if (r.version() != null && !r.version().isEmpty()) {
                    key = "validation (" + r.version() + "/" + r.category() + ")";
                } else {
                    key = "validation (" + r.category() + ")";
                }
            } else if (r.version() != null && !r.version().isEmpty()) {
                key = r.kind() + " (" + r.version() + ")";
            } else {
                key = r.kind();
            }
            GroupCounts gc = groups.computeIfAbsent(key, k -> new GroupCounts());
            switch (r.status()) {
                case "PASS" -> gc.passed++;
                case "FAIL" -> gc.failed++;
                case "SKIP" -> gc.skipped++;
                default -> {
                }
            }
        }
        if (!groups.isEmpty()) {
            b.append("### Breakdown by Suite\n\n");
            b.append("| Suite | Passed | Failed | Skipped |\n");
            b.append("| --- | ---: | ---: | ---: |\n");
            for (Map.Entry<String, GroupCounts> e : groups.entrySet()) {
                GroupCounts gc = e.getValue();
                b.append("| ").append(escapeMarkdownCell(e.getKey()))
                        .append(" | ").append(gc.passed)
                        .append(" | ").append(gc.failed)
                        .append(" | ").append(gc.skipped)
                        .append(" |\n");
            }
            b.append("\n");
        }

        List<Result> failures = new ArrayList<>();
        for (Result r : results) {
            if ("FAIL".equals(r.status())) {
                failures.add(r);
            }
        }
        if (!failures.isEmpty()) {
            b.append("## Failures\n\n");
            b.append("| Type | Fixture | Diagnostics | Details |\n");
            b.append("| --- | --- | --- | --- |\n");
            for (Result f : failures) {
                b.append("| `").append(escapeMarkdownCell(f.kind()))
                        .append("` | `").append(escapeMarkdownCell(f.label()))
                        .append("` | ").append(formatDiagnosticsCell(f.diagnostics()))
                        .append(" | ").append(escapeMarkdownCell(f.detail()))
                        .append(" |\n");
            }
            b.append("\n");
        }

        b.append("## Detailed Results\n\n");
        b.append("| Status | Type | Fixture | Diagnostics | Details |\n");
        b.append("| --- | --- | --- | --- | --- |\n");
        for (Result r : results) {
            b.append("| ").append(escapeMarkdownCell(r.status()))
                    .append(" | `").append(escapeMarkdownCell(r.kind()))
                    .append("` | `").append(escapeMarkdownCell(r.label()))
                    .append("` | ").append(formatDiagnosticsCell(r.diagnostics()))
                    .append(" | ").append(escapeMarkdownCell(r.detail()))
                    .append(" |\n");
        }
        b.append("\n");

        return b.toString();
    }

    static String formatDiagnosticsCell(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return "";
        }
        return codes.stream()
                .map(FixtureTestReport::escapeMarkdownCell)
                .filter(s -> !s.isEmpty())
                .map(s -> "`" + s + "`")
                .collect(Collectors.joining(", "));
    }

    static String escapeMarkdownCell(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\r\n", " ")
                .replace("\n", " ")
                .replace("\r", " ")
                .replace("|", "\\|")
                .trim();
    }
}
