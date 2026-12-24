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
package org.objectspace.gocfl.cli.display;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import gg.jte.CodeResolver;
import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;
import gg.jte.resolve.DirectoryCodeResolver;
import gg.jte.resolve.ResourceCodeResolver;
import org.objectspace.gocfl.cli.display.model.*;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Executors;

/**
 * Embedded HTTP server powering the interactive GOCFL web viewer.
 */
public class DisplayServer implements Closeable {

    private static final Logger log = LoggerFactory.getLogger(DisplayServer.class);

    private final String addr;
    private final String title;
    private final StorageRoot storageRoot;
    private final OcflObject singleObject;
    private final String customStaticDir;
    private final String customTemplateDir;
    private final boolean polyfilled;
    private final TemplateEngine templateEngine;

    private HttpServer server;

    public DisplayServer(
            String addr,
            String title,
            StorageRoot storageRoot,
            OcflObject singleObject,
            String customStaticDir,
            String customTemplateDir,
            boolean polyfilled
    ) {
        this.addr = (addr == null || addr.isBlank()) ? "localhost:8080" : addr;
        this.title = (title == null || title.isBlank()) ? "OCFL Archive" : title;
        this.storageRoot = storageRoot;
        this.singleObject = singleObject;
        this.customStaticDir = customStaticDir;
        this.customTemplateDir = customTemplateDir;
        this.polyfilled = polyfilled;

        CodeResolver codeResolver;
        if (customTemplateDir != null && !customTemplateDir.isBlank()) {
            codeResolver = new DirectoryCodeResolver(Path.of(customTemplateDir));
        } else {
            codeResolver = new ResourceCodeResolver("org/objectspace/gocfl/cli/display/templates");
        }
        Path classDir = Files.exists(Path.of("target")) ? Path.of("target/jte-classes") : Path.of(System.getProperty("java.io.tmpdir"), "gocfl-jte");
        this.templateEngine = TemplateEngine.create(codeResolver, classDir, ContentType.Html, getClass().getClassLoader());
    }

    public void start() throws IOException {
        String host = "localhost";
        int port = 8080;

        String cleanAddr = addr.trim();
        if (cleanAddr.startsWith(":")) {
            port = Integer.parseInt(cleanAddr.substring(1));
        } else if (cleanAddr.contains(":")) {
            String[] parts = cleanAddr.split(":", 2);
            host = parts[0].isBlank() ? "localhost" : parts[0];
            port = Integer.parseInt(parts[1]);
        } else {
            try {
                port = Integer.parseInt(cleanAddr);
            } catch (NumberFormatException e) {
                host = cleanAddr;
            }
        }

        server = HttpServer.create(new InetSocketAddress(host, port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        server.createContext("/", new RootHandler());
        server.createContext("/static/", new StaticHandler());
        server.createContext("/object/", new ObjectHandler());

        server.start();
        log.info("GOCFL display server started at http://{}:{}", host, port);
    }

    public String getUrl() {
        if (server == null) {
            return "http://" + addr;
        }
        InetSocketAddress socketAddress = server.getAddress();
        return "http://" + socketAddress.getHostString() + ":" + socketAddress.getPort();
    }

    @Override
    public void close() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    private class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String relPath = path.startsWith("/static/") ? path.substring("/static/".length()) : path;

            byte[] content = loadStaticContent(relPath);
            if (content == null) {
                send404(exchange, "Static file not found: " + relPath);
                return;
            }

            String contentType = determineMimeType(relPath);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, content.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(content);
            }
        }
    }

    private byte[] loadStaticContent(String relativePath) throws IOException {
        if (customStaticDir != null && !customStaticDir.isBlank()) {
            Path customPath = Path.of(customStaticDir, relativePath);
            if (Files.exists(customPath) && Files.isRegularFile(customPath)) {
                return Files.readAllBytes(customPath);
            }
        }

        String resourcePath = "org/objectspace/gocfl/cli/display/static/" + relativePath;
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (is != null) {
                return is.readAllBytes();
            }
        }
        return null;
    }

    private class RootHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (!"/".equals(path) && !"".equals(path)) {
                send404(exchange, "Page not found");
                return;
            }

            if (singleObject != null) {
                String id = singleObject.getInventory().getId();
                redirect(exchange, "object/id/" + DisplayUtils.pathEscape(id));
                return;
            }

            if (storageRoot == null) {
                sendError(exchange, 500, "No Storage Root or Object configured");
                return;
            }

            try {
                List<String> folders = storageRoot.getObjectFolders();
                Collections.sort(folders);
                StorageRootModel model = new StorageRootModel(title, storageRoot.toString(), folders);
                renderTemplate(exchange, "storageroot.jte", model);
            } catch (Exception e) {
                log.error("Error loading storage root objects", e);
                sendError(exchange, 500, "Error loading storage root: " + e.getMessage());
            }
        }
    }

    private class ObjectHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String rawPath = exchange.getRequestURI().getPath();
            // Path: /object/folder/{folder...} or /object/id/{id...}
            if (rawPath.startsWith("/object/folder/")) {
                handleFolderRequest(exchange, rawPath.substring("/object/folder/".length()));
            } else if (rawPath.startsWith("/object/id/")) {
                handleIdRequest(exchange, rawPath.substring("/object/id/".length()));
            } else {
                send404(exchange, "Invalid object route");
            }
        }
    }

    private void handleFolderRequest(HttpExchange exchange, String folderSubpath) throws IOException {
        String decoded = URLDecoder.decode(folderSubpath, StandardCharsets.UTF_8);
        try {
            OcflObject obj = loadObjectByFolder(decoded);
            if (obj == null) {
                send404(exchange, "Object not found in folder: " + decoded);
                return;
            }
            String id = obj.getInventory().getId();
            redirect(exchange, "../id/" + DisplayUtils.pathEscape(id));
        } catch (Exception e) {
            log.error("Failed to load object from folder: {}", decoded, e);
            sendError(exchange, 500, "Failed to load object: " + e.getMessage());
        }
    }

    private void handleIdRequest(HttpExchange exchange, String subpath) throws IOException {
        String decodedSubpath = URLDecoder.decode(subpath, StandardCharsets.UTF_8);

        // Pattern: {id} OR {id}/manifest OR {id}/version/{ver} OR {id}/detail/{checksum}/{name...}
        // OR {id}/report OR {id}/raw/{checksum}/{name...} OR {id}/download/{ver}/{name...}
        String id;
        String action = "";
        String remainder = "";

        int slashIdx = decodedSubpath.indexOf('/');
        if (slashIdx < 0) {
            id = decodedSubpath;
        } else {
            id = decodedSubpath.substring(0, slashIdx);
            String rest = decodedSubpath.substring(slashIdx + 1);
            int nextSlash = rest.indexOf('/');
            if (nextSlash < 0) {
                action = rest;
            } else {
                action = rest.substring(0, nextSlash);
                remainder = rest.substring(nextSlash + 1);
            }
        }

        OcflObject obj;
        try {
            obj = loadObjectById(id);
            if (obj == null) {
                send404(exchange, "Object not found with ID: " + id);
                return;
            }
        } catch (Exception e) {
            log.error("Failed to load object with ID: {}", id, e);
            sendError(exchange, 500, "Failed to load object: " + e.getMessage());
            return;
        }

        try {
            switch (action) {
                case "":
                case "overview":
                    renderObjectOverview(exchange, obj);
                    break;
                case "manifest":
                    renderObjectManifest(exchange, obj);
                    break;
                case "version":
                    renderObjectVersion(exchange, obj, remainder);
                    break;
                case "detail":
                    renderFileDetail(exchange, obj, remainder);
                    break;
                case "report":
                    renderObjectReport(exchange, obj);
                    break;
                case "raw":
                    serveRawFile(exchange, obj, remainder);
                    break;
                case "download":
                    serveDownloadFile(exchange, obj, remainder);
                    break;
                default:
                    send404(exchange, "Unknown object action: " + action);
                    break;
            }
        } catch (Exception e) {
            log.error("Error handling action '{}' for object ID: {}", action, id, e);
            sendError(exchange, 500, "Error rendering object page: " + e.getMessage());
        }
    }

    private OcflObject loadObjectById(String id) throws IOException {
        if (singleObject != null && id.equals(singleObject.getInventory().getId())) {
            return singleObject;
        }
        if (storageRoot == null || !storageRoot.objectExists(id)) {
            return null;
        }
        String folder = storageRoot.idToFolder(id);
        if (folder == null || folder.isBlank()) {
            return null;
        }
        ReadOnlyFileSystem objFs = FileSystemUtils.subRead(storageRoot.getReadFS(), folder);
        OcflObject obj = OcflObject.create().withReadFS(objFs);
        try {
            obj.getLoader().load();
        } catch (IOException e) {
            log.debug("Object with ID '{}' could not be loaded: {}", id, e.getMessage());
            return null;
        }
        return obj;
    }

    private OcflObject loadObjectByFolder(String folder) throws IOException {
        if (storageRoot == null) {
            return null;
        }
        ReadOnlyFileSystem objFs = FileSystemUtils.subRead(storageRoot.getReadFS(), folder);
        OcflObject obj = OcflObject.create().withReadFS(objFs);
        try {
            obj.getLoader().load();
        } catch (IOException e) {
            log.debug("Object in folder '{}' could not be loaded: {}", folder, e.getMessage());
            return null;
        }
        return obj;
    }

    private Map<String, Object> extractMetadata(OcflObject obj) {
        Map<String, Object> allMeta = new HashMap<>();
        if (obj.getExtensionManager() == null) {
            return allMeta;
        }
        for (Extension ext : obj.getExtensionManager().getExtensions()) {
            if (ext instanceof ExtensionMetadata metaExt) {
                try {
                    Map<String, Object> meta = metaExt.getMetadata(obj.getReadFS(), obj);
                    if (meta != null) {
                        allMeta.putAll(meta);
                    }
                } catch (Exception e) {
                    log.warn("Could not extract metadata from extension {}", ext.getName(), e);
                }
            }
        }
        return allMeta;
    }

    private void renderObjectOverview(HttpExchange exchange, OcflObject obj) throws IOException {
        Inventory inv = obj.getInventory();
        Map<String, VersionInfoModel> versions = buildVersionModels(inv);

        Map<String, List<String>> manifestMap = inv.getManifest() != null ? inv.getManifest().getMap() : Map.of();
        int diffFiles = manifestMap.size();

        Version headVersion = inv.getVersions() != null && inv.getHead() != null ? inv.getVersions().getVersion(inv.getHead()) : null;
        int headFiles = headVersion != null && headVersion.getState() != null ? headVersion.getState().getMap().size() : 0;

        long totalSize = 0;
        Map<String, Integer> mimeTypes = new TreeMap<>();
        Map<String, Integer> pronoms = new TreeMap<>();

        Map<String, Object> meta = extractMetadata(obj);

        ObjectModel model = new ObjectModel(
                title,
                inv.getId(),
                storageRoot != null ? storageRoot.toString() : "Local Object",
                versions,
                manifestMap,
                headFiles,
                diffFiles,
                totalSize,
                DisplayUtils.formatBytes(totalSize),
                0,
                0,
                0,
                mimeTypes,
                pronoms,
                List.of()
        );

        renderTemplate(exchange, "object.jte", model);
    }

    private void renderObjectManifest(HttpExchange exchange, OcflObject obj) throws IOException {
        Inventory inv = obj.getInventory();
        List<FileInfoModel> fileList = new ArrayList<>();

        if (inv.getManifest() != null && inv.getManifest().getMap() != null) {
            for (var entry : inv.getManifest().getMap().entrySet()) {
                String digest = entry.getKey();
                for (String path : entry.getValue()) {
                    fileList.add(new FileInfoModel(
                            path,
                            digest,
                            null,
                            null,
                            0,
                            "0 B",
                            getExtension(path),
                            Map.of()
                    ));
                }
            }
        }

        ManifestModel model = new ManifestModel(
                title,
                inv.getId(),
                storageRoot != null ? storageRoot.toString() : "Local Object",
                fileList
        );

        renderTemplate(exchange, "manifest.jte", model);
    }

    private void renderObjectVersion(HttpExchange exchange, OcflObject obj, String version) throws IOException {
        Inventory inv = obj.getInventory();
        Version ver = inv.getVersions() != null ? inv.getVersions().getVersion(VersionNumber.from(version)) : null;
        if (ver == null) {
            send404(exchange, "Version not found: " + version);
            return;
        }

        List<FileStatusModel> fileList = new ArrayList<>();
        if (ver.getState() != null && ver.getState().getMap() != null) {
            for (var entry : ver.getState().getMap().entrySet()) {
                String digest = entry.getKey();
                for (String path : entry.getValue()) {
                    fileList.add(new FileStatusModel(
                            path,
                            digest,
                            "UNCHANGED",
                            null,
                            null,
                            0,
                            "0 B",
                            getExtension(path),
                            Map.of()
                    ));
                }
            }
        }

        VersionModel model = new VersionModel(
                title,
                inv.getId(),
                version,
                storageRoot != null ? storageRoot.toString() : "Local Object",
                fileList
        );

        renderTemplate(exchange, "version.jte", model);
    }

    private void renderFileDetail(HttpExchange exchange, String remainder, OcflObject obj) throws IOException {
        // Remainder: {checksum}/{name...}
        int slashIdx = remainder.indexOf('/');
        String checksum = slashIdx >= 0 ? remainder.substring(0, slashIdx) : remainder;
        String name = slashIdx >= 0 ? remainder.substring(slashIdx + 1) : "";

        Inventory inv = obj.getInventory();
        DetailModel model = new DetailModel(
                title,
                inv.getId(),
                name,
                checksum,
                null,
                determineMimeType(name),
                0,
                "0 B",
                getExtension(name),
                storageRoot != null ? storageRoot.toString() : "Local Object",
                List.of(),
                List.of(),
                Map.of(),
                Map.of(),
                Map.of()
        );

        renderTemplate(exchange, "detail.jte", model);
    }

    private void renderFileDetail(HttpExchange exchange, OcflObject obj, String remainder) throws IOException {
        renderFileDetail(exchange, remainder, obj);
    }

    private void renderObjectReport(HttpExchange exchange, OcflObject obj) throws IOException {
        Inventory inv = obj.getInventory();
        Map<String, VersionInfoModel> versions = buildVersionModels(inv);

        List<FileInfoModel> manifestList = new ArrayList<>();
        if (inv.getManifest() != null && inv.getManifest().getMap() != null) {
            for (var entry : inv.getManifest().getMap().entrySet()) {
                String digest = entry.getKey();
                for (String path : entry.getValue()) {
                    manifestList.add(new FileInfoModel(
                            path,
                            digest,
                            null,
                            determineMimeType(path),
                            0,
                            "0 B",
                            getExtension(path),
                            Map.of()
                    ));
                }
            }
        }

        Version headVersion = inv.getVersions() != null && inv.getHead() != null ? inv.getVersions().getVersion(inv.getHead()) : null;
        int headFiles = headVersion != null && headVersion.getState() != null ? headVersion.getState().getMap().size() : 0;

        ReportModel model = new ReportModel(
                title,
                inv.getId(),
                storageRoot != null ? storageRoot.toString() : "Local Object",
                "gocfl-java",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                polyfilled,
                versions,
                manifestList,
                headFiles,
                manifestList.size(),
                0,
                "0 B",
                0,
                0,
                0,
                Map.of(),
                Map.of(),
                List.of()
        );

        renderTemplate(exchange, "report.jte", model);
    }

    private void serveRawFile(HttpExchange exchange, OcflObject obj, String remainder) throws IOException {
        // Remainder: {checksum}/{name...}
        int slashIdx = remainder.indexOf('/');
        String checksum = slashIdx >= 0 ? remainder.substring(0, slashIdx) : remainder;
        String name = slashIdx >= 0 ? remainder.substring(slashIdx + 1) : "";

        Inventory inv = obj.getInventory();
        List<String> paths = inv.getManifest() != null ? inv.getManifest().getFiles(checksum) : List.of();
        if (paths.isEmpty() && !name.isEmpty()) {
            paths = List.of(name);
        }

        if (paths.isEmpty()) {
            send404(exchange, "File not found for checksum: " + checksum);
            return;
        }

        String storagePath = paths.get(0);
        ReadOnlyFileSystem fs = obj.getReadFS();
        if (!FileSystemUtils.exists(fs, storagePath)) {
            send404(exchange, "Storage file not found: " + storagePath);
            return;
        }

        try (InputStream is = FileSystemUtils.openInputStream(fs, storagePath)) {
            byte[] bytes = is.readAllBytes();
            String mime = determineMimeType(storagePath);
            exchange.getResponseHeaders().set("Content-Type", mime);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private void serveDownloadFile(HttpExchange exchange, OcflObject obj, String remainder) throws IOException {
        // Remainder: {version}/{name...}
        int slashIdx = remainder.indexOf('/');
        String version = slashIdx >= 0 ? remainder.substring(0, slashIdx) : remainder;
        String name = slashIdx >= 0 ? remainder.substring(slashIdx + 1) : "";

        Inventory inv = obj.getInventory();
        Version ver = inv.getVersions() != null ? inv.getVersions().getVersion(VersionNumber.from(version)) : null;
        if (ver == null || ver.getState() == null) {
            send404(exchange, "Version not found: " + version);
            return;
        }

        String checksum = ver.getState().getDigest(name);
        if (checksum == null) {
            send404(exchange, "File not found in version " + version + ": " + name);
            return;
        }

        List<String> manifestPaths = inv.getManifest().getFiles(checksum);
        if (manifestPaths.isEmpty()) {
            send404(exchange, "File manifest entry missing for digest: " + checksum);
            return;
        }

        String storagePath = manifestPaths.get(0);
        ReadOnlyFileSystem fs = obj.getReadFS();
        if (!FileSystemUtils.exists(fs, storagePath)) {
            send404(exchange, "Physical file not found: " + storagePath);
            return;
        }

        try (InputStream is = FileSystemUtils.openInputStream(fs, storagePath)) {
            byte[] bytes = is.readAllBytes();
            String mime = determineMimeType(name);
            exchange.getResponseHeaders().set("Content-Type", mime);
            exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + Path.of(name).getFileName().toString() + "\"");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private Map<String, VersionInfoModel> buildVersionModels(Inventory inv) {
        Map<String, VersionInfoModel> models = new LinkedHashMap<>();
        if (inv.getVersions() != null && inv.getVersions().getJsonMap() != null) {
            for (var entry : inv.getVersions().getJsonMap().entrySet()) {
                String vNum = entry.getKey();
                Version v = entry.getValue();
                int numFiles = v.getState() != null ? v.getState().getMap().size() : 0;
                String user = v.getUser() != null ? v.getUser().getName() : "";
                String addr = v.getUser() != null ? v.getUser().getAddress() : "";
                String created = v.getCreated() != null ? v.getCreated().toString() : "";
                String msg = v.getMessage() != null ? v.getMessage() : "";

                models.put(vNum, new VersionInfoModel(
                        vNum,
                        created,
                        msg,
                        user,
                        addr,
                        numFiles,
                        0,
                        "0 B",
                        v.getState() != null ? v.getState().getMap() : Map.of()
                ));
            }
        }
        return models;
    }

    private void renderTemplate(HttpExchange exchange, String templateName, Object model) throws IOException {
        StringOutput output = new StringOutput();
        templateEngine.render(templateName, model, output);
        byte[] bytes = output.toString().getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
    }

    private void send404(HttpExchange exchange, String message) throws IOException {
        sendError(exchange, 404, message);
    }

    private void sendError(HttpExchange exchange, int code, String message) throws IOException {
        byte[] bytes = ("<h1>" + code + " Error</h1><p>" + message + "</p>").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String getExtension(String path) {
        if (path == null) return "";
        int dot = path.lastIndexOf('.');
        return dot >= 0 ? path.substring(dot) : "";
    }

    private String determineMimeType(String fileName) {
        if (fileName == null) return "application/octet-stream";
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html; charset=UTF-8";
        if (lower.endsWith(".css")) return "text/css; charset=UTF-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (lower.endsWith(".json")) return "application/json; charset=UTF-8";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".ico")) return "image/x-icon";
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".txt")) return "text/plain; charset=UTF-8";
        return "application/octet-stream";
    }
}
