package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;
import org.gocfl.ocfl.inventory.DigestAlgorithm;

import java.util.List;

/**
 * Hook interface for extensions providing additional fixity digest algorithms.
 */
public interface ExtensionFixityDigest extends Extension {

    String HOOK_NAME = "FixityDigest";

    /**
     * Returns list of additional fixity digest algorithms required by this extension.
     *
     * @return list of digest algorithms
     */
    List<DigestAlgorithm> getFixityDigests();
}
