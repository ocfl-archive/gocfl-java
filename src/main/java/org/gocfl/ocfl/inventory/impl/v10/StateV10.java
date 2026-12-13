package org.gocfl.ocfl.inventory.impl.v10;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractState;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 1.0 logical State.
 */
public class StateV10 extends AbstractState {

    @Serial
    private static final long serialVersionUID = 1L;

    public StateV10() {
        super();
    }

    @JsonCreator
    public StateV10(Map<String, List<String>> map) {
        super(map);
    }
}
