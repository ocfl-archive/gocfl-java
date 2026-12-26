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
import org.objectspace.filesystem.LocalFileSystem;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.VirtualFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.cli.GocflCli;
import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationError;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Picocli command for validating OCFL test fixture suites and running content fixture tests.
 *
 * <p>Supports a fixture root (with {@code 1.0}/{@code 1.1}), a single version folder
 * ({@code good-objects}/{@code objects}, {@code warn-objects}/{@code good-warn},
 * {@code bad-objects}/{@code bad}, {@code content}), GitHub archive wrapper folders,
 * or a flat folder of fixture objects.</p>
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

    private static final Pattern VERSION_DIR_PATTERN = Pattern.compile("^v([1-9][0-9]*)$");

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

    enum Category {
        GOOD("good"),
        WARN("warn"),
        BAD("bad");

        private final String label;

        Category(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    record FixtureCase(String version, Category category, String name, String relativePath) {
        String label() {
            if (version != null && !version.isEmpty()) {
                return version + "/" + category.label() + "/" + name;
            }
            return category.label() + "/" + name;
        }
    }

    record ContentFixture(String version, String name, String relativePath, List<String> versions, String rootPath) {
        String label() {
            if (version != null && !version.isEmpty()) {
                return version + "/content/" + name;
            }
            return "content/" + name;
        }
    }

    record FixturePlan(String rootPath, List<FixtureCase> validation, List<ContentFixture> content) {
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
                : (config.getTest() != null && config.getTest().getObjectPath() != null && !config.getTest().getObjectPath().isBlank()
                ? Path.of(config.getTest().getObjectPath()).getFileName().toString()
                : "");

        boolean isUrl = isHttpUrl(effectiveSource);
        boolean isZipSource = isUrl || effectiveSource.toLowerCase(Locale.ROOT).endsWith(".zip");
        String sourceType = isUrl ? "url-zip" : (isZipSource ? "zip" : "directory");
        boolean windowsWarn = isWindows() && !isZipSource;

        Path tempDownloadDir = null;
        int passed = 0;
        int failed = 0;
        int skipped = 0;
        List<FixtureTestReport.Result> results = new ArrayList<>();

        Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "test");

        try {
            Path localZipPath = null;
            if (isUrl) {
                if (!quiet) {
                    System.out.println("Downloading fixtures from " + effectiveSource + " ...");
                }
                tempDownloadDir = Files.createTempDirectory("gocfl-fixtures-");
                localZipPath = downloadFixtureZip(effectiveSource, tempDownloadDir);
            } else if (isZipSource) {
                localZipPath = Path.of(effectiveSource);
                if (!Files.isRegularFile(localZipPath)) {
                    System.err.println("Error: Fixture zip archive not found: " + effectiveSource);
                    return 1;
                }
            } else if (windowsWarn && !quiet) {
                System.out.println("WARNING: running OCFL fixture tests on Windows. If fixtures were checked out with Git core.autocrlf=true, text file checksums may fail. For byte-exact reference runs, use Linux/WSL with core.autocrlf=false or a GitHub .zip archive.");
            }

            try (VirtualFileSystem vfs = CliCommandSupport.createVfs(config);
                 ReadOnlyFileSystem fixtureFS = localZipPath != null
                         ? ZipReadOnlyFileSystem.openArchive(localZipPath)
                         : CliCommandSupport.openReadOnly(effectiveSource, config, vfs)) {

                FixturePlan plan = discoverPlan(fixtureFS, effectiveSource);
                if (plan.validation().isEmpty() && plan.content().isEmpty()) {
                    System.err.println("No fixture objects found in: " + effectiveSource);
                    return 1;
                }

                for (FixtureCase tc : plan.validation()) {
                    String label = tc.label();
                    if (filter != null && !filter.isBlank() && !tc.name().equals(filter)) {
                        skipped++;
                        results.add(new FixtureTestReport.Result(
                                "validation", tc.version(), tc.category().label(), tc.name(), label,
                                "SKIP", List.of(), "filtered out by -p " + filter
                        ));
                        continue;
                    }

                    ValidationStatus collector = new ValidationStatus();
                    OcflLogger logger = OcflLogger.of(LoggerFactory.getLogger(TestCommand.class))
                            .withValidationStatus(collector);
                    ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);
                    List<String> failures = new ArrayList<>();

                    try (ReadOnlyFileSystem objFS = tc.relativePath().isEmpty()
                            ? fixtureFS
                            : fixtureFS.sub(tc.relativePath())) {
                        ValidationStatus status = Ocfl.validateObject(objFS, factory, logger);
                        if (status != null && status != collector) {
                            collector.addAll(status);
                        }
                    } catch (Exception e) {
                        if (tc.category() != Category.BAD) {
                            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                            failures.add("unexpected load error: " + msg);
                        }
                    }

                    List<String> diagCodes = extractDiagnosticCodes(collector);
                    failures.addAll(fixtureDiagnosticFailures(tc, diagCodes));

                    if (failures.isEmpty()) {
                        passed++;
                        if (!quiet) {
                            System.out.println("PASS [validation] " + label);
                        }
                        results.add(new FixtureTestReport.Result(
                                "validation", tc.version(), tc.category().label(), tc.name(), label,
                                "PASS", diagCodes, ""
                        ));
                    } else {
                        failed++;
                        String detail = String.join("; ", failures);
                        System.out.println("FAIL [validation] " + label + ": " + detail);
                        results.add(new FixtureTestReport.Result(
                                "validation", tc.version(), tc.category().label(), tc.name(), label,
                                "FAIL", diagCodes, detail
                        ));
                    }
                }

                if (!skipContent) {
                    for (ContentFixture cf : plan.content()) {
                        String label = cf.label();
                        if (filter != null && !filter.isBlank() && !cf.name().equals(filter)) {
                            skipped++;
                            results.add(new FixtureTestReport.Result(
                                    "content/create-and-extract", cf.version(), "content", cf.name(), label,
                                    "SKIP", List.of(), "filtered out by -p " + filter
                            ));
                            continue;
                        }

                        ContentRunResult createResult = runContentFixture(fixtureFS, cf, extParams);
                        if (createResult.error() != null) {
                            failed++;
                            System.out.println("FAIL [content/create-and-extract] " + label + ": " + createResult.error());
                            results.add(new FixtureTestReport.Result(
                                    "content/create-and-extract", cf.version(), "content", cf.name(), label,
                                    "FAIL", createResult.diagnostics(), createResult.error()
                            ));
                        } else {
                            passed++;
                            if (!quiet) {
                                System.out.println("PASS [content/create-and-extract] " + label);
                            }
                            results.add(new FixtureTestReport.Result(
                                    "content/create-and-extract", cf.version(), "content", cf.name(), label,
                                    "PASS", createResult.diagnostics(), ""
                            ));
                        }

                        ReferenceRunResult refResult = runReferenceFixture(fixtureFS, cf, extParams);
                        if (refResult.ran()) {
                            if (refResult.error() != null) {
                                failed++;
                                System.out.println("FAIL [content/reference-extract] " + label + ": " + refResult.error());
                                results.add(new FixtureTestReport.Result(
                                        "content/reference-extract", cf.version(), "content", cf.name(), label,
                                        "FAIL", refResult.diagnostics(), refResult.error()
                                ));
                            } else {
                                passed++;
                                if (!quiet) {
                                    System.out.println("PASS [content/reference-extract] " + label);
                                }
                                results.add(new FixtureTestReport.Result(
                                        "content/reference-extract", cf.version(), "content", cf.name(), label,
                                        "PASS", refResult.diagnostics(), ""
                                ));
                            }
                        }
                    }
                }

                String summary = String.format("Fixture test summary: %d passed, %d failed, %d skipped", passed, failed, skipped);
                System.out.println();
                System.out.println(summary);

                if (reportMd != null && !reportMd.isBlank()) {
                    Path reportPath = Path.of(reportMd.trim());
                    String platform = System.getProperty("os.name", "unknown")
                            .toLowerCase(Locale.ROOT)
                            .replace(" ", "-")
                            + "/" + System.getProperty("os.arch", "unknown");
                    FixtureTestReport.ReportMeta meta = new FixtureTestReport.ReportMeta(
                            Instant.now(),
                            effectiveSource,
                            sourceType,
                            platform,
                            "java " + System.getProperty("java.version", "unknown"),
                            filter,
                            skipContent,
                            windowsWarn
                    );
                    FixtureTestReport.writeMarkdownReport(reportPath, meta, results, passed, failed, skipped);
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
            deleteRecursively(tempDownloadDir);
        }
    }

    private record ContentRunResult(List<String> diagnostics, String error) {
    }

    private record ReferenceRunResult(boolean ran, List<String> diagnostics, String error) {
    }

    private ContentRunResult runContentFixture(
            ReadOnlyFileSystem fixtureFS,
            ContentFixture cf,
            Map<String, String> extParams) {
        ValidationStatus collector = new ValidationStatus();
        OcflLogger logger = OcflLogger.of(LoggerFactory.getLogger(TestCommand.class))
                .withValidationStatus(collector);
        Path tmpDir = null;
        try {
            tmpDir = Files.createTempDirectory("gocfl-content-fixture-");
            Path storageDir = tmpDir.resolve("storage");
            Files.createDirectories(storageDir);
            OcflVersion version = parseOcflVersion(cf.version());
            String objectId = "fixture-" + cf.name();

            String objectFolder;
            try (WritableFileSystem storageFS = new LocalFileSystem(storageDir);
                 StorageRoot sr = Ocfl.initStorageRoot(storageFS, version, DigestAlgorithm.SHA512, extParams, null, logger)) {
                objectFolder = sr.idToFolder(objectId);
                Path objectDir = storageDir.resolve(objectFolder.replace('/', java.io.File.separatorChar));
                Files.createDirectories(objectDir);
                ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);
                try (WritableFileSystem objWriteFS = new LocalFileSystem(objectDir);
                     OcflObject obj = Ocfl.initObject(objWriteFS, objectId, version, DigestAlgorithm.SHA512, factory, logger)) {
                    for (String versionName : cf.versions()) {
                        String versionPath = joinPath(cf.relativePath(), versionName);
                        try (ReadOnlyFileSystem srcFS = fixtureFS.sub(versionPath);
                             VersionWriter writer = obj.startUpdate("fixture " + versionName, "gocfl fixtures", "mailto:fixtures@example.org", true)) {
                            writer.addFolder(srcFS, false, "");
                        }
                    }
                }
            }

            Path readObjDir = storageDir.resolve(objectFolder.replace('/', java.io.File.separatorChar));
            ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);
            try (ReadOnlyFileSystem readObjFS = FileSystemUtils.openLocal(readObjDir, true);
                 OcflObject loaded = Ocfl.loadObject(readObjFS, factory, logger)) {
                for (String versionName : cf.versions()) {
                    extractFixtureVersion(loaded, tmpDir, versionName);
                }
            }
            return new ContentRunResult(extractDiagnosticCodes(collector), null);
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return new ContentRunResult(extractDiagnosticCodes(collector), msg);
        } finally {
            deleteRecursively(tmpDir);
        }
    }

    private ReferenceRunResult runReferenceFixture(
            ReadOnlyFileSystem fixtureFS,
            ContentFixture cf,
            Map<String, String> extParams) {
        String objectName = "cf1".equals(cf.name()) ? "of1" : cf.name();
        String objectPath = null;
        for (String dir : List.of("good-objects", "objects")) {
            String candidate = joinPath(cf.rootPath(), dir + "/" + objectName);
            try {
                FileInfo info = fixtureFS.stat(candidate);
                if (info.directory()) {
                    objectPath = candidate;
                    break;
                }
            } catch (IOException ignored) {
            }
        }
        if (objectPath == null) {
            return new ReferenceRunResult(false, List.of(), null);
        }

        ValidationStatus collector = new ValidationStatus();
        OcflLogger logger = OcflLogger.of(LoggerFactory.getLogger(TestCommand.class))
                .withValidationStatus(collector);
        Path tmpDir = null;
        try {
            tmpDir = Files.createTempDirectory("gocfl-ref-fixture-");
            ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);
            try (ReadOnlyFileSystem objFS = fixtureFS.sub(objectPath);
                 OcflObject obj = Ocfl.loadObject(objFS, factory, logger)) {
                List<VersionNumber> versions = new ArrayList<>(obj.getInventory().getVersions().getVersionNumbers());
                versions.sort(Comparator.naturalOrder());
                for (VersionNumber vn : versions) {
                    extractFixtureVersion(obj, tmpDir, vn.text());
                }
            }
            return new ReferenceRunResult(true, extractDiagnosticCodes(collector), null);
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return new ReferenceRunResult(true, extractDiagnosticCodes(collector), msg);
        } finally {
            deleteRecursively(tmpDir);
        }
    }

    private static void extractFixtureVersion(OcflObject obj, Path tmpDir, String versionName) throws IOException {
        Path destDir = tmpDir.resolve("extract").resolve(versionName);
        Files.createDirectories(destDir);
        try (WritableFileSystem destFS = new LocalFileSystem(destDir);
             Extractor extractor = obj.getExtractor().withDestFS(destFS)) {
            extractor.extract(VersionNumber.from(versionName), false, "");
        }
    }

    private static OcflVersion parseOcflVersion(String ver) {
        if ("1.0".equals(ver)) {
            return OcflVersion.V1_0;
        }
        if ("1.1".equals(ver)) {
            return OcflVersion.V1_1;
        }
        return OcflVersion.DEFAULT;
    }

    static List<String> extractDiagnosticCodes(ValidationStatus status) {
        if (status == null || status.isEmpty()) {
            return List.of();
        }
        Set<String> codes = new TreeSet<>();
        for (ValidationError err : status.getAll()) {
            if (err != null && err.getCode() != null && err.getCode().getCode() != null) {
                String code = err.getCode().getCode().trim();
                if (!code.isEmpty()) {
                    codes.add(code);
                }
            }
        }
        return List.copyOf(codes);
    }

    static List<String> expectedFixtureCodes(String name, char severity) {
        List<String> codes = new ArrayList<>();
        if (name == null || name.isEmpty()) {
            return codes;
        }
        for (String part : name.split("_")) {
            if (part.length() != 4
                    || part.charAt(0) != severity
                    || !Character.isDigit(part.charAt(1))
                    || !Character.isDigit(part.charAt(2))
                    || !Character.isDigit(part.charAt(3))) {
                break;
            }
            codes.add(part);
        }
        return codes;
    }

    static List<String> fixtureDiagnosticFailures(FixtureCase fixture, List<String> actualCodes) {
        List<String> failures = new ArrayList<>();
        Set<String> actual = Set.copyOf(actualCodes);
        boolean errorsFound = actual.stream().anyMatch(c -> c.startsWith("E"));

        switch (fixture.category()) {
            case GOOD -> {
                if (errorsFound) {
                    failures.add("valid object reported OCFL error diagnostics");
                }
            }
            case WARN -> {
                if (errorsFound) {
                    failures.add("warning fixture reported OCFL error diagnostics");
                }
                failures.addAll(missingExpectedFixtureCodes(fixture.name(), 'W', actual));
            }
            case BAD -> failures.addAll(missingExpectedFixtureCodes(fixture.name(), 'E', actual));
        }
        return failures;
    }

    private static List<String> missingExpectedFixtureCodes(String name, char severity, Set<String> actual) {
        List<String> expected = expectedFixtureCodes(name, severity);
        if (expected.isEmpty()) {
            return List.of("no expected " + severity + "-code prefix found in fixture name");
        }
        List<String> missing = new ArrayList<>();
        for (String code : expected) {
            if (!actual.contains(code)) {
                missing.add("missing expected diagnostic code " + code);
            }
        }
        return missing;
    }

    static FixturePlan discoverPlan(ReadOnlyFileSystem fs, String sourceHint) throws Exception {
        return discoverPlan(fs, "", sourceHint);
    }

    private static FixturePlan discoverPlan(ReadOnlyFileSystem fs, String prefix, String sourceHint) throws Exception {
        List<FixtureCase> validation = new ArrayList<>();
        List<ContentFixture> content = new ArrayList<>();

        List<FileInfo> top = new ArrayList<>(fs.readDir(prefix));
        top.sort(Comparator.comparing(FileInfo::name));
        List<FileInfo> dirs = top.stream().filter(FileInfo::directory).toList();

        boolean hasVersionDirs = dirs.stream().anyMatch(e -> "1.0".equals(e.name()) || "1.1".equals(e.name()));
        boolean hasVersionFixtureDirs = dirs.stream().anyMatch(e -> isVersionFixtureDir(e.name()));

        // Layout 2b: single wrapper directory (e.g. GitHub archive top-level folder like fixtures-1.1.1/)
        if (!hasVersionDirs && !hasVersionFixtureDirs && dirs.size() == 1) {
            String nested = joinPath(prefix, dirs.get(0).name());
            List<FileInfo> nestedEntries = fs.readDir(nested);
            boolean nestedMatch = nestedEntries.stream()
                    .filter(FileInfo::directory)
                    .anyMatch(e -> "1.0".equals(e.name()) || "1.1".equals(e.name()) || isVersionFixtureDir(e.name()));
            if (nestedMatch) {
                return discoverPlan(fs, nested, sourceHint);
            }
        }

        // Layout 1: fixture root containing 1.0 / 1.1
        if (hasVersionDirs) {
            for (FileInfo verDir : dirs) {
                if ("1.0".equals(verDir.name()) || "1.1".equals(verDir.name())) {
                    String verPath = joinPath(prefix, verDir.name());
                    discoverVersionFixtures(fs, verPath, verDir.name(), validation, content);
                }
            }
            sortPlan(validation, content);
            return new FixturePlan(prefix, validation, content);
        }

        // Layout 2: single version directory containing category directories or content/
        if (hasVersionFixtureDirs) {
            String baseName = prefix.isEmpty()
                    ? safeBaseName(sourceHint)
                    : prefix.substring(prefix.lastIndexOf('/') + 1);
            String ver = ("1.0".equals(baseName) || "1.1".equals(baseName)) ? baseName : "1.1";
            discoverVersionFixtures(fs, prefix, ver, validation, content);
            sortPlan(validation, content);
            return new FixturePlan(prefix, validation, content);
        }

        // Layout 3: flat directory of OCFL object fixtures
        Category baseCategory = inferCategoryFromDirName(
                sourceHint != null ? sourceHint.toLowerCase(Locale.ROOT) : "");
        for (FileInfo entry : dirs) {
            Category cat = baseCategory != null ? baseCategory : inferCategoryFromFixtureName(entry.name());
            validation.add(new FixtureCase("", cat, entry.name(), joinPath(prefix, entry.name())));
        }
        sortPlan(validation, content);
        return new FixturePlan(prefix, validation, content);
    }

    private static void discoverVersionFixtures(
            ReadOnlyFileSystem fs,
            String verPath,
            String version,
            List<FixtureCase> validation,
            List<ContentFixture> content) throws Exception {
        List<FileInfo> entries = new ArrayList<>(fs.readDir(verPath));
        entries.sort(Comparator.comparing(FileInfo::name));
        for (FileInfo entry : entries) {
            if (!entry.directory()) {
                continue;
            }
            Category category = categoryForDir(entry.name());
            if (category != null) {
                String catPath = joinPath(verPath, entry.name());
                List<FileInfo> fixtures = new ArrayList<>(fs.readDir(catPath));
                fixtures.sort(Comparator.comparing(FileInfo::name));
                for (FileInfo fx : fixtures) {
                    if (fx.directory()) {
                        validation.add(new FixtureCase(version, category, fx.name(), joinPath(catPath, fx.name())));
                    }
                }
            } else if ("content".equals(entry.name())) {
                String contentPath = joinPath(verPath, "content");
                List<FileInfo> fixtures = new ArrayList<>(fs.readDir(contentPath));
                fixtures.sort(Comparator.comparing(FileInfo::name));
                for (FileInfo fx : fixtures) {
                    if (!fx.directory()) {
                        continue;
                    }
                    String fxPath = joinPath(contentPath, fx.name());
                    List<String> versions = contentFixtureVersions(fs.readDir(fxPath));
                    content.add(new ContentFixture(version, fx.name(), fxPath, versions, verPath));
                }
            }
        }
    }

    static List<String> contentFixtureVersions(List<FileInfo> entries) {
        record NumberedVersion(String name, int number) {
        }
        List<NumberedVersion> numbered = new ArrayList<>();
        for (FileInfo entry : entries) {
            if (!entry.directory()) {
                continue;
            }
            Matcher m = VERSION_DIR_PATTERN.matcher(entry.name());
            if (m.matches()) {
                numbered.add(new NumberedVersion(entry.name(), Integer.parseInt(m.group(1))));
            }
        }
        if (numbered.isEmpty()) {
            throw new IllegalArgumentException("No vN version directories found in content fixture");
        }
        numbered.sort(Comparator.comparingInt(NumberedVersion::number));
        List<String> versions = new ArrayList<>(numbered.size());
        for (int i = 0; i < numbered.size(); i++) {
            NumberedVersion nv = numbered.get(i);
            if (nv.number() != i + 1) {
                throw new IllegalArgumentException(
                        "Content fixture version sequence must start at v1 and be continuous: found "
                                + nv.name() + " at position " + (i + 1));
            }
            versions.add(nv.name());
        }
        return versions;
    }

    private static void sortPlan(List<FixtureCase> validation, List<ContentFixture> content) {
        validation.sort(Comparator.comparing(FixtureCase::version)
                .thenComparingInt(c -> c.category().ordinal())
                .thenComparing(FixtureCase::name));
        content.sort(Comparator.comparing(ContentFixture::version)
                .thenComparing(ContentFixture::name));
    }

    private static Category categoryForDir(String name) {
        return switch (name) {
            case "good-objects", "objects" -> Category.GOOD;
            case "warn-objects", "good-warn" -> Category.WARN;
            case "bad-objects", "bad" -> Category.BAD;
            default -> null;
        };
    }

    private static boolean isVersionFixtureDir(String name) {
        return "content".equals(name) || categoryForDir(name) != null;
    }

    private static Category inferCategoryFromDirName(String pathLower) {
        if (pathLower.contains("bad-objects") || pathLower.endsWith("/bad") || pathLower.endsWith("\\bad")) {
            return Category.BAD;
        }
        if (pathLower.contains("warn-objects") || pathLower.contains("good-warn")) {
            return Category.WARN;
        }
        if (pathLower.contains("good-objects") || pathLower.endsWith("/objects") || pathLower.endsWith("\\objects")) {
            return Category.GOOD;
        }
        return null;
    }

    private static Category inferCategoryFromFixtureName(String name) {
        if (!expectedFixtureCodes(name, 'E').isEmpty()) {
            return Category.BAD;
        }
        if (!expectedFixtureCodes(name, 'W').isEmpty()) {
            return Category.WARN;
        }
        return Category.GOOD;
    }

    private static String safeBaseName(String sourceHint) {
        if (sourceHint == null || sourceHint.isBlank()) {
            return "";
        }
        String normalized = sourceHint.replace('\\', '/');
        while (normalized.endsWith("/") && normalized.length() > 1) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        int lastSlash = normalized.lastIndexOf('/');
        return lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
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
}
