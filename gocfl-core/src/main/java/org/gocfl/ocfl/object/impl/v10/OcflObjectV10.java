package org.gocfl.ocfl.object.impl.v10;

import org.gocfl.ocfl.object.ObjectFactory;
import org.gocfl.ocfl.object.impl.AbstractOcflObject;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v1.0 implementation of {@link org.gocfl.ocfl.object.OcflObject}.
 */
public class OcflObjectV10 extends AbstractOcflObject {

    /**
     * Constructs a new {@code OcflObjectV10} with default factory {@link ObjectFactoryV10#INSTANCE}.
     */
    public OcflObjectV10() {
        this(ObjectFactoryV10.INSTANCE);
    }

    /**
     * Constructs a new {@code OcflObjectV10} with a custom factory.
     *
     * @param factory object factory
     */
    public OcflObjectV10(ObjectFactory factory) {
        super(OcflVersion.V1_0, factory);
    }
}
