package org.gocfl.ocfl.object;

import org.gocfl.ocfl.object.impl.DefaultObjectFactory;
import org.gocfl.ocfl.object.impl.v10.ObjectFactoryV10;
import org.gocfl.ocfl.object.impl.v11.ObjectFactoryV11;
import org.gocfl.ocfl.object.impl.v20.ObjectFactoryV20;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Factory interface for creating versions of {@link OcflObject}, {@link Loader}, {@link Initializer},
 * {@link Validator}, {@link Extractor}, {@link VersionWriter}, and {@link VersionFsMap}.
 */
public interface ObjectFactory {

    /**
     * Returns the OCFL specification version associated with this factory.
     *
     * @return OCFL version
     */
    OcflVersion getVersion();

    /**
     * Creates a new uninitialized {@link OcflObject} instance.
     *
     * @return new object instance
     */
    OcflObject newObject();

    /**
     * Creates a new {@link Loader} instance for this version.
     *
     * @return new loader
     */
    Loader newLoader();

    /**
     * Creates a new {@link Initializer} instance for this version.
     *
     * @return new initializer
     */
    Initializer newInitializer();

    /**
     * Creates a new {@link Validator} instance for this version.
     *
     * @return new validator
     */
    Validator newValidator();

    /**
     * Creates a new {@link Extractor} instance for this version.
     *
     * @return new extractor
     */
    Extractor newExtractor();

    /**
     * Creates a new {@link VersionWriter} instance for this version.
     *
     * @return new version writer
     */
    VersionWriter newVersionWriter();

    /**
     * Creates a new {@link VersionFsMap} instance for this version.
     *
     * @return new version FS map
     */
    VersionFsMap newVersionFsMap();

    /**
     * Returns the appropriate {@link ObjectFactory} for the specified OCFL version.
     *
     * @param version OCFL version
     * @return object factory for version
     */
    static ObjectFactory forVersion(OcflVersion version) {
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        return switch (version) {
            case V1_0 -> ObjectFactoryV10.INSTANCE;
            case V1_1 -> ObjectFactoryV11.INSTANCE;
            case V2_0 -> ObjectFactoryV20.INSTANCE;
            default -> new DefaultObjectFactory(version);
        };
    }
}
