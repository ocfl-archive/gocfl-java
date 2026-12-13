package org.gocfl.ocfl.inventory.impl.v10;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractFixity;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 1.0 Fixity block.
 */
public class FixityV10 extends AbstractFixity {

    @Serial
    private static final long serialVersionUID = 1L;

    public FixityV10() {
        super();
    }

    @JsonCreator
    public FixityV10(Map<String, Map<String, List<String>>> map) {
        super(map);
    }
}
