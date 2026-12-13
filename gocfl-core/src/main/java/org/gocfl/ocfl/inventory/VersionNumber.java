package org.gocfl.ocfl.inventory;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable representation of an OCFL version number (e.g. {@code "v1"}, {@code "v0002"}, or {@code "latest"}).
 * <p>
 * According to the OCFL specification:
 * <ul>
 *   <li>Version numbers begin with a lowercase {@code 'v'} followed by a positive integer (>= 1).</li>
 *   <li>Version numbers may be unpadded ({@code "v1"}, {@code "v2"}, ...) or zero-padded ({@code "v0001"}, {@code "v0002"}, ...).</li>
 *   <li>If zero-padded, all version numbers in an object must maintain the exact same padding length.</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#version-directories">OCFL 1.1 Version Directories</a>
 */
public final class VersionNumber implements Comparable<VersionNumber>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Regex pattern matching zero-padded OCFL version numbers (e.g. {@code "v01"}, {@code "v0002"}).
     */
    public static final Pattern ZERO_PADDED_PATTERN = Pattern.compile("^v0[0-9]+$");

    /**
     * Regex pattern matching unpadded OCFL version numbers (e.g. {@code "v1"}, {@code "v23"}).
     */
    public static final Pattern UNPADDED_PATTERN = Pattern.compile("^v[1-9][0-9]*$");

    /**
     * Constant representing version 1 ({@code "v1"}).
     */
    public static final VersionNumber V1 = new VersionNumber(1, "v1", -1);

    /**
     * Constant representing the special version identifier {@code "latest"}.
     */
    public static final VersionNumber LATEST = new VersionNumber(0, "latest", -1);

    private final int number;
    private final String text;
    private final int paddingLength;

    private VersionNumber(int number, String text, int paddingLength) {
        this.number = number;
        this.text = Objects.requireNonNull(text, "text must not be null");
        this.paddingLength = paddingLength;
    }

    /**
     * Checks if a string represents a valid OCFL version number (e.g. {@code "v1"}, {@code "v0002"}).
     *
     * @param versionString string to test
     * @return {@code true} if valid OCFL version number format
     */
    public static boolean isValidVersionNumber(String versionString) {
        if (versionString == null || versionString.isBlank()) {
            return false;
        }
        String trimmed = versionString.trim();
        return ZERO_PADDED_PATTERN.matcher(trimmed).matches() || UNPADDED_PATTERN.matcher(trimmed).matches();
    }

    /**
     * Creates an unpadded {@link VersionNumber} (e.g. {@code "v1"}, {@code "v2"}).
     *
     * @param number positive version number (&gt;= 1)
     * @return a new VersionNumber
     * @throws IllegalArgumentException if number &lt;= 0
     */
    public static VersionNumber of(int number) {
        if (number <= 0) {
            throw new IllegalArgumentException("Version number must be greater than zero, got: " + number);
        }
        if (number == 1) {
            return V1;
        }
        return new VersionNumber(number, "v" + number, -1);
    }

    /**
     * Creates a zero-padded {@link VersionNumber}.
     *
     * @param number positive version number (&gt;= 1)
     * @param paddingLength length of zero padding according to OCFL rules (e.g. 2 for {@code "v001"})
     * @return a new VersionNumber
     * @throws IllegalArgumentException if number &lt;= 0
     */
    public static VersionNumber of(int number, int paddingLength) {
        if (number <= 0) {
            throw new IllegalArgumentException("Version number must be greater than zero, got: " + number);
        }
        if (paddingLength <= 0) {
            return of(number);
        }
        String formatted = String.format("v0%0" + paddingLength + "d", number);
        return new VersionNumber(number, formatted, paddingLength);
    }

    /**
     * Returns the special {@link VersionNumber} representing {@code "latest"}.
     *
     * @return the LATEST constant
     */
    public static VersionNumber ofLatest() {
        return LATEST;
    }

    /**
     * Parses an OCFL version number string (e.g. {@code "v1"}, {@code "v0002"}, {@code "latest"}).
     *
     * @param versionString string to parse
     * @return parsed VersionNumber instance
     * @throws IllegalArgumentException if versionString is null or blank
     */
    @JsonCreator
    public static VersionNumber from(String versionString) {
        if (versionString == null || versionString.isBlank()) {
            throw new IllegalArgumentException("Version string must not be null or blank");
        }
        String trimmed = versionString.trim();
        if ("latest".equalsIgnoreCase(trimmed)) {
            return LATEST;
        }
        if (ZERO_PADDED_PATTERN.matcher(trimmed).matches()) {
            String digits = trimmed.substring(1);
            int num = Integer.parseInt(digits);
            int pad = trimmed.length() - 2;
            return new VersionNumber(num, trimmed, pad);
        }
        if (UNPADDED_PATTERN.matcher(trimmed).matches()) {
            int num = Integer.parseInt(trimmed.substring(1));
            return new VersionNumber(num, trimmed, -1);
        }
        // Fallback for non-standard or custom version representations
        String stripped = trimmed.replaceAll("^[^0-9]+", "");
        int num = 0;
        try {
            if (!stripped.isEmpty()) {
                num = Integer.parseInt(stripped);
            }
        } catch (NumberFormatException ignored) {
        }
        return new VersionNumber(num, trimmed, -1);
    }

    /**
     * Returns the numerical integer value of this version number (e.g. {@code 1} for {@code "v1"}).
     *
     * @return positive integer version number
     */
    public int number() {
        return number;
    }

    /**
     * Alias for {@link #number()}.
     *
     * @return integer version number
     */
    public int getNumber() {
        return number;
    }

    /**
     * Alias for {@link #number()}.
     *
     * @return integer version number
     */
    public int intValue() {
        return number;
    }

    /**
     * Checks if this version number is valid (positive integer &gt;= 1).
     *
     * @return {@code true} if valid positive version number
     */
    public boolean isValid() {
        return number > 0;
    }

    /**
     * Returns the exact text representation of this version number (e.g. {@code "v1"}, {@code "v0002"}).
     *
     * @return version string
     */
    @JsonValue
    public String text() {
        return text;
    }

    /**
     * Alias for {@link #text()}.
     *
     * @return version string
     */
    public String getText() {
        return text;
    }

    /**
     * Checks if this version number is zero-padded.
     *
     * @return {@code true} if zero-padded
     */
    public boolean isPadded() {
        return paddingLength >= 0;
    }

    /**
     * Alias for {@link #isPadded()}.
     *
     * @return {@code true} if zero-padded
     */
    public boolean isZeroPadded() {
        return isPadded();
    }

    /**
     * Returns the padding length of this version number, or {@code -1} if unpadded.
     *
     * @return padding length
     */
    public int paddingLength() {
        return paddingLength;
    }

    /**
     * Alias for {@link #paddingLength()}.
     *
     * @return padding length
     */
    public int padding() {
        return paddingLength;
    }

    /**
     * Alias for {@link #paddingLength()}.
     *
     * @return padding length
     */
    public int getPadding() {
        return paddingLength;
    }

    /**
     * Alias for {@link #paddingLength()}.
     *
     * @return padding length
     */
    public int getPaddingLength() {
        return paddingLength;
    }

    /**
     * Checks if this version number represents the special {@code "latest"} pointer.
     *
     * @return {@code true} if latest
     */
    public boolean isLatest() {
        return this == LATEST || "latest".equalsIgnoreCase(text);
    }

    /**
     * Returns the next sequential version number, preserving the padding style of this instance.
     *
     * @return the next VersionNumber
     */
    public VersionNumber next() {
        if (isLatest()) {
            throw new IllegalStateException("Cannot call next() on 'latest' version number");
        }
        if (isPadded()) {
            return of(number + 1, paddingLength);
        }
        return of(number + 1);
    }

    /**
     * Alias for {@link #next()}.
     *
     * @return the next VersionNumber
     */
    public VersionNumber nextVersion() {
        return next();
    }

    /**
     * Returns the next sequential version number with the specified zero padding length.
     *
     * @param padding length of zero padding (e.g. 3 for {@code "v0002"}), or &lt;= 0 for unpadded
     * @return the next VersionNumber with specified padding
     */
    public VersionNumber nextVersion(int padding) {
        if (isLatest()) {
            throw new IllegalStateException("Cannot call nextVersion() on 'latest' version number");
        }
        if (padding > 0) {
            return of(number + 1, padding);
        }
        return of(number + 1);
    }

    /**
     * Returns the previous sequential version number, preserving padding style.
     *
     * @return the previous VersionNumber
     * @throws IllegalStateException if already at version 1
     */
    public VersionNumber previous() {
        if (isLatest()) {
            throw new IllegalStateException("Cannot call previous() on 'latest' version number");
        }
        if (number <= 1) {
            throw new IllegalStateException("No previous version before version 1");
        }
        if (isPadded()) {
            return of(number - 1, paddingLength);
        }
        return of(number - 1);
    }

    /**
     * Checks if this version number is strictly less than another version number.
     *
     * @param other version number to compare
     * @return {@code true} if less than other
     */
    public boolean isLessThan(VersionNumber other) {
        return compareTo(other) < 0;
    }

    /**
     * Checks if this version number is strictly greater than another version number.
     *
     * @param other version number to compare
     * @return {@code true} if greater than other
     */
    public boolean isGreaterThan(VersionNumber other) {
        return compareTo(other) > 0;
    }

    /**
     * Checks if this version number is at least (greater than or equal to) another version number.
     *
     * @param other version number to compare
     * @return {@code true} if at least other
     */
    public boolean isAtLeast(VersionNumber other) {
        return compareTo(other) >= 0;
    }

    @Override
    public int compareTo(VersionNumber o) {
        if (o == null) {
            return 1;
        }
        if (this.isLatest() && o.isLatest()) {
            return 0;
        }
        if (this.isLatest()) {
            return 1;
        }
        if (o.isLatest()) {
            return -1;
        }
        return Integer.compare(this.number, o.number);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VersionNumber that)) return false;
        return number == that.number && Objects.equals(text, that.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(number, text);
    }

    @Override
    public String toString() {
        return text;
    }
}
