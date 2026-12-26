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

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Formats build version details and direct Maven module dependencies,
 * mirroring {@code info/buildinfo.go} in {@code ../gocfl/gocfl-cli}.
 */
public final class BuildInfo {

    private static final String CLI_GROUP_ID = "org.objectspace.gocfl";
    private static final String CLI_ARTIFACT_ID = "gocfl-cli";
    private static final String CLI_POM_RESOURCE = "/META-INF/maven/" + CLI_GROUP_ID + "/" + CLI_ARTIFACT_ID + "/pom.xml";

    /**
     * Describes a direct Maven dependency and its resolved version.
     *
     * @param coordinates {@code groupId:artifactId}
     * @param version     resolved version string (may be empty if unavailable)
     */
    public record DependencyInfo(String coordinates, String version) {
    }

    /**
     * Snapshot of build and VCS metadata used to format {@code gocfl version} output.
     */
    public record BuildMetadata(
            String modulePath,
            String moduleVersion,
            String javaVersion,
            String vcsRevision,
            String vcsTime,
            String vcsModified,
            List<DependencyInfo> directDependencies
    ) {
    }

    private BuildInfo() {
    }

    /**
     * Collects build metadata from {@code git.properties}, runtime JVM properties,
     * and embedded/local Maven descriptors and formats it for {@code gocfl version}.
     *
     * @return formatted version and dependency summary
     */
    public static String formatVersionInfo() {
        return formatVersionInfo(loadBuildMetadata());
    }

    /**
     * Formats the given {@link BuildMetadata} in a {@code go.mod}-inspired layout
     * matching {@code gocfl version} in the Go CLI.
     *
     * @param meta build metadata to format
     * @return formatted multi-line string ending with a newline
     */
    public static String formatVersionInfo(BuildMetadata meta) {
        StringBuilder b = new StringBuilder();
        if (meta.modulePath() != null && !meta.modulePath().isBlank()) {
            b.append("module ").append(meta.modulePath());
            if (meta.moduleVersion() != null && !meta.moduleVersion().isBlank()) {
                b.append(' ').append(meta.moduleVersion());
            }
            b.append('\n');
        }
        if (meta.javaVersion() != null && !meta.javaVersion().isBlank()) {
            b.append("java ").append(meta.javaVersion()).append('\n');
        }
        if (meta.vcsRevision() != null && !meta.vcsRevision().isBlank()) {
            b.append("vcs.revision ").append(meta.vcsRevision()).append('\n');
        }
        if (meta.vcsTime() != null && !meta.vcsTime().isBlank()) {
            b.append("vcs.time ").append(meta.vcsTime()).append('\n');
        }
        if (meta.vcsModified() != null && !meta.vcsModified().isBlank()) {
            b.append("vcs.modified ").append(meta.vcsModified()).append('\n');
        }

        List<DependencyInfo> deps = meta.directDependencies();
        if (deps != null && !deps.isEmpty()) {
            b.append("\nrequire (\n");
            for (DependencyInfo dep : deps) {
                b.append('\t').append(dep.coordinates());
                if (dep.version() != null && !dep.version().isBlank()) {
                    b.append(' ').append(dep.version());
                }
                b.append('\n');
            }
            b.append(")\n");
        }
        return b.toString();
    }

    /**
     * Loads build metadata from {@code /git.properties} and Maven POM/properties metadata.
     *
     * @return populated {@link BuildMetadata}
     */
    public static BuildMetadata loadBuildMetadata() {
        Properties gitProps = VersionProvider.loadGitProperties();

        String version = firstNonBlank(
                gitProps.getProperty("git.build.version"),
                packageImplementationVersion(),
                "1.0.0-SNAPSHOT"
        );
        String revision = nullIfBlank(gitProps.getProperty("git.commit.id"));
        String commitTime = nullIfBlank(gitProps.getProperty("git.commit.time"));
        String dirty = nullIfBlank(gitProps.getProperty("git.dirty"));
        String javaVersion = System.getProperty("java.version", "");

        List<DependencyInfo> directDeps = loadDirectDependencies(version);

        return new BuildMetadata(
                CLI_GROUP_ID + ":" + CLI_ARTIFACT_ID,
                version,
                javaVersion,
                revision,
                commitTime,
                dirty,
                directDeps
        );
    }

    static List<DependencyInfo> parseDirectDependencies(InputStream pomStream, Map<String, String> fallbackVersions, String projectVersion)
            throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        dbf.setNamespaceAware(false);
        Document doc = dbf.newDocumentBuilder().parse(pomStream);
        Element root = doc.getDocumentElement();

        Map<String, String> props = new HashMap<>();
        if (projectVersion != null && !projectVersion.isBlank()) {
            props.put("project.version", projectVersion);
        }
        readProperties(root, props);

        Element depsEl = directChild(root, "dependencies");
        if (depsEl == null) {
            return List.of();
        }

        List<DependencyInfo> result = new ArrayList<>();
        NodeList children = depsEl.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (!(node instanceof Element depEl) || !"dependency".equals(depEl.getTagName())) {
                continue;
            }
            String scope = childText(depEl, "scope");
            if ("test".equals(scope) || "provided".equals(scope) || "import".equals(scope)) {
                continue;
            }
            String groupId = resolvePlaceholders(childText(depEl, "groupId"), props);
            String artifactId = resolvePlaceholders(childText(depEl, "artifactId"), props);
            if (groupId == null || groupId.isBlank() || artifactId == null || artifactId.isBlank()) {
                continue;
            }
            String coords = groupId + ":" + artifactId;
            String version = resolvePlaceholders(childText(depEl, "version"), props);
            if (version == null || version.isBlank()) {
                version = readMavenPomPropertiesVersion(groupId, artifactId);
            }
            if ((version == null || version.isBlank()) && fallbackVersions != null) {
                version = fallbackVersions.get(coords);
            }
            result.add(new DependencyInfo(coords, version != null ? version : ""));
        }
        return result;
    }

    private static List<DependencyInfo> loadDirectDependencies(String projectVersion) {
        Map<String, String> managedVersions = loadParentManagedVersions(projectVersion);

        try (InputStream embeddedPom = BuildInfo.class.getResourceAsStream(CLI_POM_RESOURCE)) {
            if (embeddedPom != null) {
                return parseDirectDependencies(embeddedPom, managedVersions, projectVersion);
            }
        } catch (Exception ignored) {
            // Fall back to filesystem pom.xml below
        }

        for (Path candidate : List.of(Path.of("pom.xml"), Path.of(CLI_ARTIFACT_ID, "pom.xml"))) {
            if (!Files.isRegularFile(candidate)) {
                continue;
            }
            try (InputStream in = Files.newInputStream(candidate)) {
                if (isCliModulePom(candidate)) {
                    return parseDirectDependencies(in, managedVersions, projectVersion);
                }
            } catch (Exception ignored) {
                // Continue trying other candidates
            }
        }
        return List.of();
    }

    private static boolean isCliModulePom(Path pomPath) {
        try {
            String content = Files.readString(pomPath);
            return content.contains("<artifactId>" + CLI_ARTIFACT_ID + "</artifactId>");
        } catch (IOException e) {
            return false;
        }
    }

    private static Map<String, String> loadParentManagedVersions(String projectVersion) {
        Map<String, String> versions = new HashMap<>();
        for (Path candidate : List.of(Path.of("pom.xml"), Path.of("..", "pom.xml"))) {
            if (!Files.isRegularFile(candidate)) {
                continue;
            }
            try (InputStream in = Files.newInputStream(candidate)) {
                DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
                dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                Document doc = dbf.newDocumentBuilder().parse(in);
                Element root = doc.getDocumentElement();
                Element depMgmt = directChild(root, "dependencyManagement");
                if (depMgmt == null) {
                    continue;
                }
                Map<String, String> props = new HashMap<>();
                String selfVersion = firstNonBlank(childText(root, "version"), projectVersion);
                if (selfVersion != null && !selfVersion.isBlank()) {
                    props.put("project.version", selfVersion);
                }
                readProperties(root, props);

                Element depsEl = directChild(depMgmt, "dependencies");
                if (depsEl == null) {
                    continue;
                }
                NodeList children = depsEl.getChildNodes();
                for (int i = 0; i < children.getLength(); i++) {
                    Node node = children.item(i);
                    if (!(node instanceof Element depEl) || !"dependency".equals(depEl.getTagName())) {
                        continue;
                    }
                    String groupId = resolvePlaceholders(childText(depEl, "groupId"), props);
                    String artifactId = resolvePlaceholders(childText(depEl, "artifactId"), props);
                    String version = resolvePlaceholders(childText(depEl, "version"), props);
                    if (groupId != null && artifactId != null && version != null && !version.isBlank()) {
                        versions.put(groupId + ":" + artifactId, version);
                    }
                }
                break;
            } catch (Exception ignored) {
                // Gracefully ignore unreadable parent pom.xml
            }
        }
        return versions;
    }

    private static String readMavenPomPropertiesVersion(String groupId, String artifactId) {
        String resourcePath = "/META-INF/maven/" + groupId + "/" + artifactId + "/pom.properties";
        try (InputStream in = BuildInfo.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                return null;
            }
            Properties props = new Properties();
            props.load(in);
            return nullIfBlank(props.getProperty("version"));
        } catch (IOException ignored) {
            return null;
        }
    }

    private static void readProperties(Element root, Map<String, String> target) {
        Element propsEl = directChild(root, "properties");
        if (propsEl == null) {
            return;
        }
        NodeList children = propsEl.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element el) {
                String value = el.getTextContent();
                if (value != null && !value.isBlank()) {
                    target.put(el.getTagName(), value.trim());
                }
            }
        }
    }

    private static String resolvePlaceholders(String value, Map<String, String> props) {
        if (value == null || !value.contains("${")) {
            return value;
        }
        String resolved = value;
        for (Map.Entry<String, String> entry : props.entrySet()) {
            resolved = resolved.replace("${" + entry.getKey() + "}", entry.getValue());
        }
        return resolved;
    }

    private static Element directChild(Element parent, String tagName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element el && tagName.equals(el.getTagName())) {
                return el;
            }
        }
        return null;
    }

    private static String childText(Element parent, String tagName) {
        Element child = directChild(parent, tagName);
        if (child == null) {
            return null;
        }
        String text = child.getTextContent();
        return text != null ? text.trim() : null;
    }

    private static String packageImplementationVersion() {
        Package pkg = GocflCli.class.getPackage();
        return pkg != null ? pkg.getImplementationVersion() : null;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    private static String nullIfBlank(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
