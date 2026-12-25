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

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.VirtualFileSystem;
import org.objectspace.gocfl.cli.GocflCli;
import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;
import picocli.CommandLine.Spec;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Picocli command for extracting metadata from an OCFL object.
 *
 * <p>Corresponds to the {@code gocfl extractmeta} command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "extractmeta",
        description = "Extracts metadata from an OCFL object (local path, s3://, or vfs:/ URI)"
)
public class ExtractMetaCommand implements Callable<Integer> {

    private static final ObjectMapper JSON_MAPPER = createJsonMapper();

    private static ObjectMapper createJsonMapper() {
        SimpleModule timeModule = new SimpleModule();
        timeModule.addSerializer(OffsetDateTime.class, new JsonSerializer<>() {
            @Override
            public void serialize(OffsetDateTime value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
                gen.writeString(value.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            }
        });
        return new ObjectMapper()
                .registerModule(timeModule)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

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
            description = "Path or URI to the OCFL storage root",
            paramLabel = "<path>"
    )
    private String storageRootPath;

    @Option(
            names = {"--object-path", "-p"},
            description = "Object path to extract metadata from",
            paramLabel = "<path>"
    )
    private String objectPath;

    @Option(
            names = {"--object-id", "-i"},
            description = "Object ID to extract metadata from",
            paramLabel = "<id>"
    )
    private String objectId;

    @Option(
            names = {"--version"},
            description = "Object version to extract metadata from (default: latest)",
            paramLabel = "<version>"
    )
    private String version;

    @Option(
            names = {"--format"},
            description = "Output format (json, human)",
            paramLabel = "<format>"
    )
    private String format;

    @Option(
            names = {"--output"},
            description = "Output file path (default: stdout)",
            paramLabel = "<file>"
    )
    private String output;

    @Option(
            names = {"--obfuscate"},
            description = "Obfuscate extracted metadata"
    )
    private Boolean obfuscate;

    @Option(
            names = {"--quiet", "-q"},
            description = "Suppress informative console output",
            defaultValue = "false"
    )
    private boolean quiet;

    @Override
    public Integer call() {
        if (storageRootPath == null || storageRootPath.isBlank()) {
            System.err.println("Error: Missing required parameter <path>");
            return 1;
        }

        GocflConfig config = CliCommandSupport.loadConfig(root);

        String effectiveObjectPath = objectPath != null && !objectPath.isBlank()
                ? objectPath.trim()
                : (config.getExtractMeta() != null ? config.getExtractMeta().getObjectPath() : "");
        String effectiveObjectId = objectId != null && !objectId.isBlank()
                ? objectId.trim()
                : (config.getExtractMeta() != null ? config.getExtractMeta().getObjectId() : "");

        if (effectiveObjectPath != null && !effectiveObjectPath.isBlank()
                && effectiveObjectId != null && !effectiveObjectId.isBlank()) {
            System.err.println("Error: Do not use --object-path and --object-id at the same time");
            return 1;
        }
        if ((effectiveObjectPath == null || effectiveObjectPath.isBlank())
                && (effectiveObjectId == null || effectiveObjectId.isBlank())) {
            System.err.println("Error: Must specify either --object-id or --object-path");
            return 1;
        }

        String effectiveFormat = format != null && !format.isBlank()
                ? format.trim()
                : (config.getExtractMeta() != null ? config.getExtractMeta().getFormat() : "json");
        effectiveFormat = effectiveFormat.toLowerCase(Locale.ROOT);
        if (!effectiveFormat.equals("json") && !effectiveFormat.equals("human")) {
            System.err.println("Error: Invalid format '" + effectiveFormat + "'. Expected 'json' or 'human'.");
            return 1;
        }

        boolean effectiveObfuscate = obfuscate != null
                ? obfuscate
                : (config.getExtractMeta() != null && config.getExtractMeta().isObfuscate());

        String effectiveOutput = output != null && !output.isBlank()
                ? output.trim()
                : (config.getExtractMeta() != null ? config.getExtractMeta().getOutput() : "");

        OcflLogger logger = quiet ? OcflLogger.nop() : OcflLogger.of(LoggerFactory.getLogger(ExtractMetaCommand.class));

        try (VirtualFileSystem vfs = CliCommandSupport.createVfs(config);
             ReadOnlyFileSystem rootFS = CliCommandSupport.openReadOnly(storageRootPath, config, vfs)) {

            Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "extractmeta");
            ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);

            StorageRoot storageRoot = Ocfl.loadStorageRoot(rootFS, factory, logger);
            String resolvedObjRelPath = effectiveObjectId != null && !effectiveObjectId.isBlank()
                    ? storageRoot.idToFolder(effectiveObjectId)
                    : effectiveObjectPath;

            try (ReadOnlyFileSystem objFS = rootFS.sub(resolvedObjRelPath)) {
                OcflObject obj = Ocfl.loadObject(objFS, factory, logger);
                Metadata metadata;
                try (Extractor extractor = obj.getExtractor()) {
                    metadata = extractor.getMetadata();
                }

                if (effectiveObfuscate && metadata != null) {
                    metadata.obfuscate();
                }

                String rendered;
                if (effectiveFormat.equals("human")) {
                    StringBuilder sb = new StringBuilder();
                    if (metadata != null) {
                        sb.append("ID: ").append(metadata.getId()).append('\n');
                        sb.append("Digest Algorithm: ").append(metadata.getDigestAlgorithm()).append('\n');
                        sb.append("Head: ").append(metadata.getHead()).append('\n');
                        sb.append("Versions: ").append(metadata.getVersions() != null ? metadata.getVersions().size() : 0).append('\n');
                        sb.append("Files: ").append(metadata.getFiles() != null ? metadata.getFiles().size() : 0).append('\n');
                    }
                    rendered = sb.toString();
                } else {
                    rendered = JSON_MAPPER.writeValueAsString(metadata != null ? metadata : new Metadata());
                }

                if (effectiveOutput != null && !effectiveOutput.isBlank()) {
                    Path outFile = Path.of(effectiveOutput);
                    if (outFile.getParent() != null && !Files.exists(outFile.getParent())) {
                        Files.createDirectories(outFile.getParent());
                    }
                    Files.writeString(outFile, rendered, StandardCharsets.UTF_8);
                } else {
                    System.out.println(rendered);
                }
            }

            if (logger.hasErrors()) {
                System.err.println("extractmeta completed with errors.");
                return 1;
            }
            return 0;
        } catch (Exception e) {
            System.err.println("Error extracting metadata from '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }
    }
}
