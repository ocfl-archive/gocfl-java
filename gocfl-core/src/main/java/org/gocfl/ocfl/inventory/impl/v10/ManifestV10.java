package org.gocfl.ocfl.inventory.impl.v10;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractManifest;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 1.0 Manifest.
 */
public class ManifestV10 extends AbstractManifest {

    @Serial
    private static final long serialVersionUID = 1L;

    public ManifestV10() {
        super();
    }

    @JsonCreator
    public ManifestV10(Map<String, List<String>> map) {
        super(map);
    }
}
