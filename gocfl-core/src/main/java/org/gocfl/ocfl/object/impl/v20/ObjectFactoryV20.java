package org.gocfl.ocfl.object.impl.v20;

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
 * Factory for OCFL v2.0 objects.
 */
public final class ObjectFactoryV20 implements ObjectFactory {

    public static final ObjectFactoryV20 INSTANCE = new ObjectFactoryV20();

    private ObjectFactoryV20() {
    }

    @Override
    public OcflVersion getVersion() {
        return OcflVersion.V2_0;
    }

    @Override
    public OcflObject newObject() {
        return new OcflObjectV20(this);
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
