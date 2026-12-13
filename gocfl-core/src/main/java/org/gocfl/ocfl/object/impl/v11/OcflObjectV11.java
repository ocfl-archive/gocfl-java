package org.gocfl.ocfl.object.impl.v11;

import org.gocfl.ocfl.object.ObjectFactory;
import org.gocfl.ocfl.object.impl.AbstractOcflObject;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v1.1 implementation of {@link org.gocfl.ocfl.object.OcflObject}.
 */
public class OcflObjectV11 extends AbstractOcflObject {

    /**
     * Constructs a new {@code OcflObjectV11} with default factory {@link ObjectFactoryV11#INSTANCE}.
     */
    public OcflObjectV11() {
        this(ObjectFactoryV11.INSTANCE);
    }

    /**
     * Constructs a new {@code OcflObjectV11} with a custom factory.
     *
     * @param factory object factory
     */
    public OcflObjectV11(ObjectFactory factory) {
        super(OcflVersion.V1_1, factory);
    }
}
