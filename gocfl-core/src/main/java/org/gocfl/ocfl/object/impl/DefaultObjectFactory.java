package org.gocfl.ocfl.object.impl;

import org.gocfl.ocfl.object.Extractor;
import org.gocfl.ocfl.object.Initializer;
import org.gocfl.ocfl.object.Loader;
import org.gocfl.ocfl.object.ObjectFactory;
import org.gocfl.ocfl.object.OcflObject;
import org.gocfl.ocfl.object.Validator;
import org.gocfl.ocfl.object.VersionFsMap;
import org.gocfl.ocfl.object.VersionWriter;
import org.gocfl.ocfl.object.impl.v10.OcflObjectV10;
import org.gocfl.ocfl.object.impl.v11.OcflObjectV11;
import org.gocfl.ocfl.object.impl.v20.OcflObjectV20;
import org.gocfl.ocfl.version.OcflVersion;

import java.util.Objects;

/**
 * Standard implementation of {@link ObjectFactory}.
 */
public class DefaultObjectFactory implements ObjectFactory {

    private final OcflVersion version;

    /**
     * Constructs a new {@code DefaultObjectFactory} for the specified OCFL version.
     *
     * @param version OCFL specification version
     */
    public DefaultObjectFactory(OcflVersion version) {
        this.version = Objects.requireNonNull(version, "version must not be null");
    }

    @Override
    public OcflVersion getVersion() {
        return version;
    }

    @Override
    public OcflObject newObject() {
        return switch (version) {
            case V1_0 -> new OcflObjectV10();
            case V1_1 -> new OcflObjectV11();
            case V2_0 -> new OcflObjectV20();
            default -> new OcflObjectV11();
        };
    }

    @Override
    public Loader newLoader() {
        return new DefaultObjectLoader();
    }

    @Override
    public Initializer newInitializer() {
        return new DefaultObjectInitializer();
    }

    @Override
    public Validator newValidator() {
        return new DefaultObjectValidator();
    }

    @Override
    public Extractor newExtractor() {
        return new DefaultObjectExtractor();
    }

    @Override
    public VersionWriter newVersionWriter() {
        return new DefaultVersionWriter();
    }

    @Override
    public VersionFsMap newVersionFsMap() {
        return new DefaultVersionFsMap();
    }
}
