package org.gocfl.ocfl.version;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Represents an Oxford Common File Layout (OCFL) specification version.
 * <p>
 * Defines the supported OCFL specification versions and provides utilities
 * for version comparison, validation, Namaste file detection, and specification access.
 * </p>
 */
public enum OcflVersion implements Comparable<OcflVersion> {

    /**
     * OCFL Standard Version 1.0.
     */
    V1_0("1.0", 1.0, "ocfl_spec_1.0.md"),

    /**
     * OCFL Standard Version 1.1.
     */
    V1_1("1.1", 1.1, "ocfl_spec_1.1.md"),

    /**
     * Future OCFL Version 2.0.
     */
    V2_0("2.0", 2.0, null);

    // Aliases for Go gocfl compatibility
    public static final OcflVersion V10 = V1_0;
    public static final OcflVersion V11 = V1_1;
    public static final OcflVersion V20 = V2_0;

    /**
     * Default OCFL version used when no version is specified.
     */
    public static final OcflVersion DEFAULT = V1_1;

    /**
     * Immutable list of all valid and supported OCFL versions.
     */
    public static final List<OcflVersion> VALID_VERSIONS = List.of(V1_1, V1_0, V2_0);

    /**
     * Mapping from OCFL version to its floating-point representation for numeric comparison.
     */
    public static final Map<OcflVersion, Double> FLOAT_VERSIONS = Map.of(
            V1_1, 1.1,
            V1_0, 1.0,
            V2_0, 2.0
    );

    /**
     * Regular expression pattern for the Namaste file in the OCFL storage root.
     * E.g. {@code 0=ocfl_1.1}
     */
    public static final Pattern OCFL_STORAGE_ROOT_VERSION_NAMASTE_PATTERN =
            Pattern.compile("^0=ocfl_([0-9]+\\.[0-9]+)$");

    /**
     * Regular expression pattern for the Namaste file in an OCFL object root.
     * E.g. {@code 0=ocfl_object_1.1}
     */
    public static final Pattern OCFL_OBJECT_VERSION_NAMASTE_PATTERN =
            Pattern.compile("^0=ocfl_object_([0-9]+\\.[0-9]+)$");

    public static final Pattern STORAGE_ROOT_NAMASTE_PATTERN = OCFL_STORAGE_ROOT_VERSION_NAMASTE_PATTERN;
    public static final Pattern OBJECT_ROOT_NAMASTE_PATTERN = OCFL_OBJECT_VERSION_NAMASTE_PATTERN;

    /**
     * Full markdown text of the OCFL 1.0 specification.
     */
    public static final String OCFL_SPEC_1_0;

    /**
     * Full markdown text of the OCFL 1.1 specification.
     */
    public static final String OCFL_SPEC_1_1;

    /**
     * Immutable map of OCFL versions to their respective specification documents.
     */
    public static final Map<OcflVersion, String> SPECS;

    static {
        OCFL_SPEC_1_0 = loadResourceString("ocfl_spec_1.0.md");
        OCFL_SPEC_1_1 = loadResourceString("ocfl_spec_1.1.md");

        Map<OcflVersion, String> specMap = new EnumMap<>(OcflVersion.class);
        if (OCFL_SPEC_1_0 != null) {
            specMap.put(V1_0, OCFL_SPEC_1_0);
        }
        if (OCFL_SPEC_1_1 != null) {
            specMap.put(V1_1, OCFL_SPEC_1_1);
        }
        SPECS = Collections.unmodifiableMap(specMap);
    }

    private final String version;
    private final double floatVersion;
    private final String specResourceName;

    OcflVersion(String version, double floatVersion, String specResourceName) {
        this.version = version;
        this.floatVersion = floatVersion;
        this.specResourceName = specResourceName;
    }

    /**
     * Returns the version string, e.g. "1.0", "1.1", or "2.0".
     *
     * @return the version string
     */
    public String getVersion() {
        return version;
    }

    /**
     * Alias for {@link #getVersion()}.
     *
     * @return the version string
     */
    public String getVersionString() {
        return version;
    }

    public String getStorageRootNamasteContent() {
        return "ocfl_" + version;
    }

    public String getObjectNamasteContent() {
        return "ocfl_object_" + version;
    }

    /**
     * Alias for {@link #getVersion()}.
     *
     * @return the version string
     */
    public String version() {
        return version;
    }

    /**
     * Returns the float representation of the version for numerical comparisons.
     *
     * @return version as double
     */
    public double getFloatVersion() {
        return floatVersion;
    }

    /**
     * Alias for {@link #getFloatVersion()}.
     *
     * @return version as double
     */
    public double floatValue() {
        return floatVersion;
    }

    /**
     * Returns the Namaste filename for a storage root corresponding to this version.
     * E.g. "0=ocfl_1.1"
     *
     * @return storage root Namaste file name
     */
    public String getStorageRootNamasteFileName() {
        return "0=ocfl_" + version;
    }

    /**
     * Returns the Namaste filename for an object root corresponding to this version.
     * E.g. "0=ocfl_object_1.1"
     *
     * @return object root Namaste file name
     */
    public String getObjectNamasteFileName() {
        return "0=ocfl_object_" + version;
    }

    /**
     * Returns the specification document text as Markdown if available.
     *
     * @return optional specification markdown content
     */
    public Optional<String> getSpec() {
        return Optional.ofNullable(SPECS.get(this));
    }

    /**
     * Alias for {@link #getSpec()}.
     *
     * @return optional specification markdown content
     */
    public Optional<String> spec() {
        return getSpec();
    }

    /**
     * Checks if this version is less than another version.
     *
     * @param other the version to compare to
     * @return {@code true} if this version is strictly less than {@code other}
     */
    public boolean isLessThan(OcflVersion other) {
        return less(this, other);
    }

    /**
     * Checks if this version is greater than another version.
     *
     * @param other the version to compare to
     * @return {@code true} if this version is strictly greater than {@code other}
     */
    public boolean isGreaterThan(OcflVersion other) {
        return other != null && less(other, this);
    }

    /**
     * Checks if this version is at least (greater than or equal to) another version.
     *
     * @param other the version to compare to
     * @return {@code true} if this version is greater than or equal to {@code other}
     */
    public boolean isAtLeast(OcflVersion other) {
        if (this == other) {
            return true;
        }
        return isGreaterThan(other);
    }

    @Override
    public String toString() {
        return version;
    }

    /**
     * Checks if the given OCFL version is supported.
     *
     * @param ver version to check
     * @return {@code true} if the version is valid and supported
     */
    public static boolean isValidVersion(OcflVersion ver) {
        return ver != null && VALID_VERSIONS.contains(ver);
    }

    /**
     * Checks if the given version string corresponds to a valid supported OCFL version.
     *
     * @param versionStr version string to check, e.g. "1.1"
     * @return {@code true} if valid
     */
    public static boolean isValidVersion(String versionStr) {
        return find(versionStr).map(OcflVersion::isValidVersion).orElse(false);
    }

    /**
     * Compares two OCFL versions and returns {@code true} if {@code ver} is less than {@code ver2}.
     * Returns {@code false} if either version is null or invalid.
     *
     * @param ver  first version
     * @param ver2 second version
     * @return {@code true} if {@code ver} is less than {@code ver2}
     */
    public static boolean less(OcflVersion ver, OcflVersion ver2) {
        if (!isValidVersion(ver) || !isValidVersion(ver2)) {
            return false;
        }
        Double f1 = FLOAT_VERSIONS.get(ver);
        Double f2 = FLOAT_VERSIONS.get(ver2);
        if (f1 == null || f2 == null) {
            return false;
        }
        return f1 < f2;
    }

    /**
     * Finds an {@link OcflVersion} by its version string (e.g. "1.0", "1.1", "2.0", "v1.1", "ocfl_1.1").
     *
     * @param versionString the version string to search for
     * @return an {@link Optional} containing the matched version, or empty if not found
     */
    public static Optional<OcflVersion> find(String versionString) {
        if (versionString == null || versionString.isBlank()) {
            return Optional.empty();
        }
        String normalized = versionString.trim();
        if (normalized.startsWith("v") || normalized.startsWith("V")) {
            normalized = normalized.substring(1).trim();
        }
        if (normalized.startsWith("ocfl_") || normalized.startsWith("OCFL_")) {
            normalized = normalized.substring(5).trim();
        }
        for (OcflVersion v : values()) {
            if (v.version.equalsIgnoreCase(normalized) || v.name().equalsIgnoreCase(normalized)) {
                return Optional.of(v);
            }
        }
        return Optional.empty();
    }

    /**
     * Parses an {@link OcflVersion} from a version string.
     *
     * @param versionString the version string, e.g. "1.1"
     * @return the matching {@link OcflVersion}
     * @throws IllegalArgumentException if the version string does not match any known version
     */
    public static OcflVersion from(String versionString) {
        return find(versionString)
                .orElseThrow(() -> new IllegalArgumentException("Unknown or unsupported OCFL version: '" + versionString + "'"));
    }

    /**
     * Extracts an {@link OcflVersion} from a Namaste storage root filename (e.g. {@code 0=ocfl_1.1}).
     *
     * @param namasteFileName the filename to inspect
     * @return {@link Optional} of matched version, or empty if not matching
     */
    public static Optional<OcflVersion> extractFromStorageRootNamaste(String namasteFileName) {
        if (namasteFileName == null) {
            return Optional.empty();
        }
        Matcher matcher = OCFL_STORAGE_ROOT_VERSION_NAMASTE_PATTERN.matcher(namasteFileName.trim());
        if (matcher.matches()) {
            String verStr = matcher.group(1);
            return find(verStr);
        }
        return Optional.empty();
    }

    /**
     * Extracts an {@link OcflVersion} from an OCFL object Namaste filename (e.g. {@code 0=ocfl_object_1.1}).
     *
     * @param namasteFileName the filename to inspect
     * @return {@link Optional} of matched version, or empty if not matching
     */
    public static Optional<OcflVersion> extractFromObjectNamaste(String namasteFileName) {
        if (namasteFileName == null) {
            return Optional.empty();
        }
        Matcher matcher = OCFL_OBJECT_VERSION_NAMASTE_PATTERN.matcher(namasteFileName.trim());
        if (matcher.matches()) {
            String verStr = matcher.group(1);
            return find(verStr);
        }
        return Optional.empty();
    }

    private static String loadResourceString(String resourceName) {
        try (InputStream is = OcflVersion.class.getResourceAsStream(resourceName)) {
            if (is == null) {
                return null;
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
