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

import org.objectspace.filesystem.FileInfo;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.VirtualFileSystem;
import org.objectspace.gocfl.cli.GocflCli;
import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;
import picocli.CommandLine.Spec;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Picocli command for validating OCFL test fixture suites.
 *
 * <p>Supports flat fixture folders (e.g. {@code bad-objects}), version folders ({@code good-objects},
 * {@code warn-objects}, {@code bad-objects}), and fixture roots containing {@code 1.0}/{@code 1.1}.</p>
 *
 * <p>Corresponds to the {@code gocfl test} (alias {@code gocfl fixtures}) command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "test",
        aliases = {"fixtures"},
        description = "Checks gocfl against OCFL test fixtures (folder, .zip archive, HTTP(S) .zip URL, s3://, or vfs:/ URI)"
)
public class TestCommand implements Callable<Integer> {

    @ParentCommand
    private GocflCli root;

    @Spec
    private CommandSpec spec;

    @Option(
            names = {"--help", "-h"},
            usageHelp = true,
            description = "Show this help message and exit."
    )
    private boolean helpRequested;

    @Parameters(
            index = "0",
            arity = "0..1",
            description = "Path or URI to test fixtures (defaults to [test].fixturepath in gocfl.toml)",
            paramLabel = "<fixture-path>"
    )
    private String fixturePath;

    @Option(
            names = {"--object-path", "-p"},
            description = "Filter to a single fixture folder name",
            paramLabel = "<name>"
    )
    private String objectPath;

    @Option(
            names = {"--skip-content"},
            description = "Skip content fixture create/extract tests",
            defaultValue = "false"
    )
    private boolean skipContent;

    @Option(
            names = {"--report-md"},
            description = "Write a Markdown test report to the given file path",
            paramLabel = "<file>"
    )
    private String reportMd;

    @Option(
            names = {"--quiet", "-q"},
            description = "Suppress informative console output",
            defaultValue = "false"
    )
    private boolean quiet;

    private record FixtureCase(String category, String name, String relativePath, boolean expectValid) {
    }

    @Override
    public Integer call() {
        GocflConfig config = CliCommandSupport.loadConfig(root);

        String effectiveSource = fixturePath != null && !fixturePath.isBlank()
                ? fixturePath.trim()
                : (config.getTest() != null ? config.getTest().getFixturePath() : "");
        if (effectiveSource == null || effectiveSource.isBlank()) {
            System.err.println("Error: Missing fixture path (pass argument or set [test].fixturepath in gocfl.toml)");
            return 1;
        }

        String filter = objectPath != null && !objectPath.isBlank()
                ? objectPath.trim()
                : (config.getTest() != null && config.getTest().getObjectPath() != null
                ? Path.of(config.getTest().getObjectPath()).getFileName().toString()
                : "");

        boolean isUrl = isHttpUrl(effectiveSource);
        boolean isZipSource = isUrl || effectiveSource.toLowerCase(Locale.ROOT).endsWith(".zip");
        Path tempDir = null;
        String resolvedSource = effectiveSource;

        int passed = 0;
        int failed = 0;
        int skipped = 0;
        String sourceType = isUrl ? "url-zip" : (isZipSource ? "zip" : "directory");
        StringBuilder report = new StringBuilder("# GOCFL Fixture Test Report\n\n");
        report.append("- Source: `").append(effectiveSource).append("`\n");
        report.append("- Source type: `").append(sourceType).append("`\n\n");
        report.append("| Status | Category | Fixture | Detail |\n");
        report.append("| --- | --- | --- | --- |\n");

        Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "test");

        try {
            if (isUrl) {
                if (!quiet) {
                    System.out.println("Downloading fixtures from " + effectiveSource + " ...");
                }
                tempDir = Files.createTempDirectory("gocfl-fixtures-");
                Path zipFile = downloadFixtureZip(effectiveSource, tempDir);
                Path extractDir = tempDir.resolve("extracted");
                extractZip(zipFile, extractDir);
                resolvedSource = extractDir.toString();
            } else if (isZipSource) {
                tempDir = Files.createTempDirectory("gocfl-fixtures-");
                Path zipPath = Path.of(effectiveSource);
                if (!Files.isRegularFile(zipPath)) {
                    System.err.println("Error: Fixture zip archive not found: " + effectiveSource);
                    return 1;
                }
                Path extractDir = tempDir.resolve("extracted");
                extractZip(zipPath, extractDir);
                resolvedSource = extractDir.toString();
            } else if (isWindows() && !quiet) {
                System.out.println("WARNING: running OCFL fixture tests on Windows. If fixtures were checked out with Git core.autocrlf=true, text file checksums may fail. For byte-exact reference runs, use Linux/WSL with core.autocrlf=false or a GitHub .zip archive.");
            }

            try (VirtualFileSystem vfs = CliCommandSupport.createVfs(config);
                 ReadOnlyFileSystem fixtureFS = CliCommandSupport.openReadOnly(resolvedSource, config, vfs)) {

                List<FixtureCase> cases = discoverFixtures(fixtureFS, effectiveSource);
                if (cases.isEmpty()) {
                    System.err.println("No fixture objects found in: " + effectiveSource);
                    return 1;
                }

                for (FixtureCase tc : cases) {
                    if (filter != null && !filter.isBlank() && !tc.name().equals(filter)) {
                        skipped++;
                        report.append("| SKIP | ").append(tc.category()).append(" | `").append(tc.name())
                                .append("` | filtered out by -p ").append(filter).append(" |\n");
                        continue;
                    }

                    OcflLogger logger = OcflLogger.of(LoggerFactory.getLogger(TestCommand.class));
                    ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);

                    boolean isValid;
                    String detail = "";
                    try (ReadOnlyFileSystem objFS = tc.relativePath().isEmpty() ? fixtureFS : fixtureFS.sub(tc.relativePath())) {
                        ValidationStatus status = Ocfl.validateObject(objFS, factory, logger);
                        isValid = status.isValid() && !status.hasErrors() && !logger.hasErrors();
                        if (!isValid) {
                            detail = status.getErrors().size() + " error(s)";
                        }
                    } catch (Exception e) {
                        isValid = false;
                        detail = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                    }

                    boolean ok = (isValid == tc.expectValid());
                    if (ok) {
                        passed++;
                        if (!quiet) {
                            System.out.println("PASS [" + tc.category() + "] " + tc.name());
                        }
                        report.append("| PASS | ").append(tc.category()).append(" | `").append(tc.name())
                                .append("` | ").append(detail.replace("|", "\\|")).append(" |\n");
                    } else {
                        failed++;
                        String msg = "expected " + (tc.expectValid() ? "valid" : "invalid")
                                + ", got " + (isValid ? "valid" : "invalid")
                                + (detail.isEmpty() ? "" : " (" + detail + ")");
                        System.out.println("FAIL [" + tc.category() + "] " + tc.name() + ": " + msg);
                        report.append("| FAIL | ").append(tc.category()).append(" | `").append(tc.name())
                                .append("` | ").append(msg.replace("|", "\\|")).append(" |\n");
                    }
                }

                String summary = String.format("Fixture test summary: %d passed, %d failed, %d skipped", passed, failed, skipped);
                System.out.println();
                System.out.println(summary);
                report.append("\n").append(summary).append("\n");

                if (reportMd != null && !reportMd.isBlank()) {
                    Path reportPath = Path.of(reportMd.trim());
                    if (reportPath.getParent() != null && !Files.exists(reportPath.getParent())) {
                        Files.createDirectories(reportPath.getParent());
                    }
                    Files.writeString(reportPath, report.toString(), StandardCharsets.UTF_8);
                    if (!quiet) {
                        System.out.println("Markdown report written to " + reportPath);
                    }
                }

                return failed > 0 ? 1 : 0;
            }
        } catch (Exception e) {
            System.err.println("Error running fixture tests from '" + effectiveSource + "': " + e.getMessage());
            return 1;
        } finally {
            deleteRecursively(tempDir);
        }
    }

    private static List<FixtureCase> discoverFixtures(ReadOnlyFileSystem fs, String sourceHint) throws Exception {
        return discoverFixtures(fs, "", sourceHint);
    }

    private static List<FixtureCase> discoverFixtures(ReadOnlyFileSystem fs, String prefix, String sourceHint) throws Exception {
        List<FixtureCase> out = new ArrayList<>();
        List<FileInfo> top = new ArrayList<>(fs.readDir(prefix));
        top.sort(Comparator.comparing(FileInfo::name));

        // Handle GitHub archive wrapper directory (e.g. fixtures-main/)
        List<FileInfo> dirs = top.stream().filter(FileInfo::directory).toList();
        boolean hasCategoryDirs = dirs.stream().anyMatch(e -> isCategory(e.name()));
        boolean hasVersionDirs = dirs.stream().anyMatch(e -> e.name().equals("1.0") || e.name().equals("1.1"));
        if (!hasCategoryDirs && !hasVersionDirs && dirs.size() == 1) {
            String nested = joinPath(prefix, dirs.get(0).name());
            List<FileInfo> nestedEntries = fs.readDir(nested);
            boolean nestedMatch = nestedEntries.stream()
                    .filter(FileInfo::directory)
                    .anyMatch(e -> isCategory(e.name()) || e.name().equals("1.0") || e.name().equals("1.1"));
            if (nestedMatch) {
                return discoverFixtures(fs, nested, sourceHint);
            }
        }

        if (hasVersionDirs) {
            for (FileInfo verDir : dirs) {
                if (!verDir.name().equals("1.0") && !verDir.name().equals("1.1")) {
                    continue;
                }
                String verPath = joinPath(prefix, verDir.name());
                List<FileInfo> cats = new ArrayList<>(fs.readDir(verPath));
                cats.sort(Comparator.comparing(FileInfo::name));
                for (FileInfo cat : cats) {
                    if (cat.directory() && isCategory(cat.name())) {
                        String catPath = joinPath(verPath, cat.name());
                        addCategoryFixtures(fs, catPath, verDir.name() + "/" + cat.name(),
                                !"bad-objects".equals(cat.name()), out);
                    }
                }
            }
        } else if (hasCategoryDirs) {
            for (FileInfo cat : dirs) {
                if (isCategory(cat.name())) {
                    String catPath = joinPath(prefix, cat.name());
                    addCategoryFixtures(fs, catPath, cat.name(), !"bad-objects".equals(cat.name()), out);
                }
            }
        } else {
            boolean expectValid = !sourceHint.toLowerCase(Locale.ROOT).contains("bad-objects");
            String category = expectValid ? "good-objects" : "bad-objects";
            for (FileInfo entry : dirs) {
                out.add(new FixtureCase(category, entry.name(), joinPath(prefix, entry.name()), expectValid));
            }
        }
        return out;
    }

    private static String joinPath(String prefix, String name) {
        if (prefix == null || prefix.isEmpty()) {
            return name;
        }
        return prefix + "/" + name;
    }

    private static boolean isHttpUrl(String input) {
        if (input == null) {
            return false;
        }
        String lower = input.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static Path downloadFixtureZip(String url, Path targetDir) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(30))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMinutes(2))
                .GET()
                .build();
        Path zipPath = targetDir.resolve("fixtures.zip");
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("HTTP " + response.statusCode() + " while downloading " + url);
        }
        try (InputStream in = response.body()) {
            Files.copy(in, zipPath, StandardCopyOption.REPLACE_EXISTING);
        }
        return zipPath;
    }

    private static void extractZip(Path zipFile, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        Path normalizedRoot = targetDir.toAbsolutePath().normalize();
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipFile))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path resolved = normalizedRoot.resolve(entry.getName()).normalize();
                if (!resolved.startsWith(normalizedRoot)) {
                    throw new IOException("Refusing to extract zip entry outside target directory: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(resolved);
                } else {
                    if (resolved.getParent() != null) {
                        Files.createDirectories(resolved.getParent());
                    }
                    Files.copy(zis, resolved, StandardCopyOption.REPLACE_EXISTING);
                }
                zis.closeEntry();
            }
        }
    }

    private static void deleteRecursively(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private static void addCategoryFixtures(
            ReadOnlyFileSystem fs,
            String basePath,
            String categoryLabel,
            boolean expectValid,
            List<FixtureCase> out) throws Exception {
        List<FileInfo> entries = new ArrayList<>(fs.readDir(basePath));
        entries.sort(Comparator.comparing(FileInfo::name));
        for (FileInfo entry : entries) {
            if (entry.directory()) {
                out.add(new FixtureCase(categoryLabel, entry.name(), basePath + "/" + entry.name(), expectValid));
            }
        }
    }

    private static boolean isCategory(String name) {
        return name.equals("good-objects") || name.equals("warn-objects") || name.equals("bad-objects");
    }
}
