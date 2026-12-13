package org.gocfl.ocfl.inventory;

import java.io.Serial;
import java.io.Serializable;
import java.util.*;

/**
 * Contains flattened metadata for a logical file across its versions, storage locations, and checksums.
 */
public class FileMetadata implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Map<DigestAlgorithm, String> checksums;
    private List<String> internalName;
    private Map<String, List<String>> versionName;
    private Map<String, Object> extension;

    /**
     * Constructs a new empty FileMetadata instance.
     */
    public FileMetadata() {
        this.checksums = new LinkedHashMap<>();
        this.internalName = new ArrayList<>();
        this.versionName = new LinkedHashMap<>();
        this.extension = new LinkedHashMap<>();
    }

    /**
     * Returns the auxiliary checksums for this file.
     *
     * @return map of digest algorithm to checksum string
     */
    public Map<DigestAlgorithm, String> getChecksums() {
        return checksums;
    }

    /**
     * Sets the auxiliary checksums.
     *
     * @param checksums map of algorithm to checksum
     */
    public void setChecksums(Map<DigestAlgorithm, String> checksums) {
        this.checksums = checksums != null ? checksums : new LinkedHashMap<>();
    }

    /**
     * Returns the physical storage path(s) of this file in the object content directories.
     *
     * @return list of physical storage paths
     */
    public List<String> getInternalName() {
        return internalName;
    }

    /**
     * Sets the physical storage path(s).
     *
     * @param internalName list of physical storage paths
     */
    public void setInternalName(List<String> internalName) {
        this.internalName = internalName != null ? internalName : new ArrayList<>();
    }

    /**
     * Returns the logical file names per version (keyed by version string, e.g. {@code "v1"}).
     *
     * @return map of version string to list of logical file paths
     */
    public Map<String, List<String>> getVersionName() {
        return versionName;
    }

    /**
     * Sets the logical file names per version.
     *
     * @param versionName map of version string to logical paths
     */
    public void setVersionName(Map<String, List<String>> versionName) {
        this.versionName = versionName != null ? versionName : new LinkedHashMap<>();
    }

    /**
     * Returns extension metadata for this file.
     *
     * @return map of extension properties
     */
    public Map<String, Object> getExtension() {
        return extension;
    }

    /**
     * Sets extension metadata for this file.
     *
     * @param extension map of extension properties
     */
    public void setExtension(Map<String, Object> extension) {
        this.extension = extension != null ? extension : new LinkedHashMap<>();
    }
}
