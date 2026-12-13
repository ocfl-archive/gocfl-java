package org.gocfl.ocfl.object.impl.v11;

import org.gocfl.ocfl.object.Extractor;
import org.gocfl.ocfl.object.Initializer;
import org.gocfl.ocfl.object.Loader;
import org.gocfl.ocfl.object.ObjectFactory;
import org.gocfl.ocfl.object.OcflObject;
import org.gocfl.ocfl.object.Validator;
import org.gocfl.ocfl.object.VersionFsMap;
import org.gocfl.ocfl.object.VersionWriter;
import org.gocfl.ocfl.object.impl.DefaultObjectExtractor;
import org.gocfl.ocfl.object.impl.DefaultObjectInitializer;
import org.gocfl.ocfl.object.impl.DefaultObjectLoader;
import org.gocfl.ocfl.object.impl.DefaultObjectValidator;
import org.gocfl.ocfl.object.impl.DefaultVersionFsMap;
import org.gocfl.ocfl.object.impl.DefaultVersionWriter;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Factory for OCFL v1.1 objects.
 */
public final class ObjectFactoryV11 implements ObjectFactory {

    public static final ObjectFactoryV11 INSTANCE = new ObjectFactoryV11();

    private ObjectFactoryV11() {
    }

    @Override
    public OcflVersion getVersion() {
        return OcflVersion.V1_1;
    }

    @Override
    public OcflObject newObject() {
        return new OcflObjectV11(this);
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
