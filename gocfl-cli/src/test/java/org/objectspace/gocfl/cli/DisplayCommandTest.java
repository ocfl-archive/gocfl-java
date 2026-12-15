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
package org.objectspace.gocfl.cli;

import org.objectspace.gocfl.cli.cmd.DisplayCommand;
import org.objectspace.gocfl.cli.display.DisplayServer;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration and unit tests for {@link DisplayCommand} and {@link DisplayServer}.
 */
@DisplayName("CLI Display Command & Server Tests")
public class DisplayCommandTest {

    @Test
    @DisplayName("Should display command help information")
    public void testDisplayHelp() {
        int exitCode = GocflCli.execute("display", "--help");
        assertThat(exitCode).isEqualTo(0);
    }

    @Test
    @DisplayName("Should serve storage root, object, manifest, version, detail, report and raw downloads")
    public void testDisplayServerEndpoints(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path srcPath = tempDir.resolve("src-data");

        Files.createDirectories(srcPath.resolve("sub"));
        Files.writeString(srcPath.resolve("file1.txt"), "Hello OCFL World!");
        Files.writeString(srcPath.resolve("sub/file2.txt"), "Nested file content.");

        String objectId = "obj-display-001";

        int createExit = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-m", "Initial commit for display test",
                "-u", "Test Committer",
                "-a", "mailto:test@example.org"
        );
        assertThat(createExit).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);

        // Start DisplayServer on dynamic/free port
        try (DisplayServer server = new DisplayServer("127.0.0.1:0", "Test Archive", storageRoot, null, null, null, false)) {
            server.start();
            String baseUrl = server.getUrl();
            HttpClient client = HttpClient.newHttpClient();

            // 1. Storage Root overview (/)
            HttpResponse<String> rootResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(rootResp.statusCode()).isEqualTo(200);
            assertThat(rootResp.body()).contains("Test Archive");
            assertThat(rootResp.body()).contains("Storage Root Objects");

            // 2. Static CSS file
            HttpResponse<String> cssResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/static/css/interface.css")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(cssResp.statusCode()).isEqualTo(200);
            assertThat(cssResp.headers().firstValue("Content-Type").orElse("")).contains("text/css");

            // 3. Object Overview (/object/id/{id})
            HttpResponse<String> objResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/object/id/" + objectId)).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(objResp.statusCode()).isEqualTo(200);
            assertThat(objResp.body()).contains("OCFL Object: " + objectId);
            assertThat(objResp.body()).contains("v1");

            // 4. Object Manifest (/object/id/{id}/manifest)
            HttpResponse<String> manifestResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/object/id/" + objectId + "/manifest")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(manifestResp.statusCode()).isEqualTo(200);
            assertThat(manifestResp.body()).contains("Object Manifest");
            assertThat(manifestResp.body()).contains("file1.txt");

            // 5. Version State (/object/id/{id}/version/v1)
            HttpResponse<String> versionResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/object/id/" + objectId + "/version/v1")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(versionResp.statusCode()).isEqualTo(200);
            assertThat(versionResp.body()).contains("Version: v1");
            assertThat(versionResp.body()).contains("file1.txt");

            // 5b. File Detail (/object/id/{id}/detail/dummychecksum/v1/content/file1.txt)
            HttpResponse<String> detailResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/object/id/" + objectId + "/detail/dummychecksum/v1/content/file1.txt")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(detailResp.statusCode()).isEqualTo(200);
            assertThat(detailResp.body()).contains("File Details");
            assertThat(detailResp.body()).contains("v1/content/file1.txt");

            // 6. Report (/object/id/{id}/report)
            HttpResponse<String> reportResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/object/id/" + objectId + "/report")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(reportResp.statusCode()).isEqualTo(200);
            assertThat(reportResp.body()).contains("OCFL Archive Report");
            assertThat(reportResp.body()).contains(objectId);

            // 7. Download version file (/object/id/{id}/download/v1/file1.txt)
            HttpResponse<String> downloadResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/object/id/" + objectId + "/download/v1/file1.txt")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(downloadResp.statusCode()).isEqualTo(200);
            assertThat(downloadResp.body()).isEqualTo("Hello OCFL World!");

            // 8. Download sub file
            HttpResponse<String> subResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/object/id/" + objectId + "/download/v1/sub/file2.txt")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(subResp.statusCode()).isEqualTo(200);
            assertThat(subResp.body()).isEqualTo("Nested file content.");

            // 9. 404 for non-existent object
            HttpResponse<String> notFoundResp = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/object/id/non-existent-obj")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertThat(notFoundResp.statusCode()).isEqualTo(404);
        }
    }

    @Test
    @DisplayName("Should execute display command with --no-block")
    public void testDisplayCommandExecution(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-cmd");
        Path srcPath = tempDir.resolve("src-cmd");

        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("data.txt"), "Display CLI test");

        GocflCli.execute("create", rootPath.toString(), srcPath.toString(), "-i", "cli-obj-1");

        int exitCode = GocflCli.execute(
                "display",
                rootPath.toString(),
                "--addr", "127.0.0.1:0",
                "--title", "CLI Display Test",
                "--no-block"
        );
        assertThat(exitCode).isEqualTo(0);
    }
}
