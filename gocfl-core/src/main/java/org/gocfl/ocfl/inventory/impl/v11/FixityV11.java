package org.gocfl.ocfl.inventory.impl.v11;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractFixity;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 1.1 Fixity block.
 */
public class FixityV11 extends AbstractFixity {

    @Serial
    private static final long serialVersionUID = 1L;

    public FixityV11() {
        super();
    }

    @JsonCreator
    public FixityV11(Map<String, Map<String, List<String>>> map) {
        super(map);
    }
}
