/*
 * Copyright 2026 University Library Basel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.objectspace.gocfl.extensions;

import org.objectspace.gocfl.extensions.contentsubpath.ContentSubpathExtension;
import org.objectspace.gocfl.extensions.digest0001.DigestAlgorithms0001Extension;
import org.objectspace.gocfl.extensions.digest0009.DigestAlgorithms0009Extension;
import org.objectspace.gocfl.extensions.filesystem.FilesystemExtension;
import org.objectspace.gocfl.extensions.indexer.IndexerExtension;
import org.objectspace.gocfl.extensions.layout0002.FlatDirectStorageLayout0002Extension;
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Extension;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Extension;
import org.objectspace.gocfl.extensions.layout0006.FlatOmitPrefixStorageLayout0006Extension;
import org.objectspace.gocfl.extensions.layout0007.NTupleOmitPrefixStorageLayout0007Extension;
import org.objectspace.gocfl.extensions.layout0010.DifferentialNTupleOmitPrefixStorageLayout0010Extension;
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Extension;
import org.objectspace.gocfl.extensions.layout0012.HashAndNoPrefixIdNTupleStorageLayout0012Extension;
import org.objectspace.gocfl.extensions.metafile.MetafileExtension;
import org.objectspace.gocfl.extensions.mets.MetsExtension;
import org.objectspace.gocfl.extensions.thumbnail.ThumbnailExtension;
import org.objectspace.gocfl.extensions.timestamp.TimestampExtension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.util.Map;
import java.util.Objects;

/**
 * Registry and convenience factory for standard and community OCFL extensions.
 *
 * @author Juergen Enge
 */
public final class GocflExtensions {

    private GocflExtensions() {
    }

    /**
     * Registers all standard and community numbered OCFL extensions into the provided {@link ExtensionFactory}.
     *
     * @param factory extension factory to populate
     * @return the same factory for chaining
     */
    public static ExtensionFactory registerAll(ExtensionFactory factory) {
        Objects.requireNonNull(factory, "factory must not be null");

        factory.registerExtension(DigestAlgorithms0001Extension.NAME, DigestAlgorithms0001Extension::new, DigestAlgorithms0001Extension.SPECIFICATION_DOC);
        factory.registerExtension(FlatDirectStorageLayout0002Extension.NAME, FlatDirectStorageLayout0002Extension::new, FlatDirectStorageLayout0002Extension.SPECIFICATION_DOC);
        factory.registerExtension(HashAndIdNTupleStorageLayout0003Extension.NAME, HashAndIdNTupleStorageLayout0003Extension::new, HashAndIdNTupleStorageLayout0003Extension.SPECIFICATION_DOC);
        factory.registerExtension(HashedNTupleStorageLayout0004Extension.NAME, HashedNTupleStorageLayout0004Extension::new, HashedNTupleStorageLayout0004Extension.SPECIFICATION_DOC);
        factory.registerExtension(FlatOmitPrefixStorageLayout0006Extension.NAME, FlatOmitPrefixStorageLayout0006Extension::new, FlatOmitPrefixStorageLayout0006Extension.SPECIFICATION_DOC);
        factory.registerExtension(NTupleOmitPrefixStorageLayout0007Extension.NAME, NTupleOmitPrefixStorageLayout0007Extension::new, NTupleOmitPrefixStorageLayout0007Extension.SPECIFICATION_DOC);
        factory.registerExtension(DigestAlgorithms0009Extension.NAME, DigestAlgorithms0009Extension::new, DigestAlgorithms0009Extension.SPECIFICATION_DOC);
        factory.registerExtension(DifferentialNTupleOmitPrefixStorageLayout0010Extension.NAME, DifferentialNTupleOmitPrefixStorageLayout0010Extension::new, DifferentialNTupleOmitPrefixStorageLayout0010Extension.SPECIFICATION_DOC);
        factory.registerExtension("NNNN-differential-n-tuple-omit-prefix-storage-layout", DifferentialNTupleOmitPrefixStorageLayout0010Extension::new, DifferentialNTupleOmitPrefixStorageLayout0010Extension.SPECIFICATION_DOC);
        factory.registerExtension(DirectCleanPathLayout0011Extension.NAME, DirectCleanPathLayout0011Extension::new, DirectCleanPathLayout0011Extension.SPECIFICATION_DOC);
        factory.registerExtension("NNNN-direct-clean-path-layout", DirectCleanPathLayout0011Extension::new, DirectCleanPathLayout0011Extension.SPECIFICATION_DOC);
        factory.registerExtension(HashAndNoPrefixIdNTupleStorageLayout0012Extension.NAME, HashAndNoPrefixIdNTupleStorageLayout0012Extension::new, HashAndNoPrefixIdNTupleStorageLayout0012Extension.SPECIFICATION_DOC);
        factory.registerExtension("NNNN-hash-and-no-prefix-id-n-tuple-storage-layout", HashAndNoPrefixIdNTupleStorageLayout0012Extension::new, HashAndNoPrefixIdNTupleStorageLayout0012Extension.SPECIFICATION_DOC);
        factory.registerExtension(ContentSubpathExtension.NAME, ContentSubpathExtension::new, ContentSubpathExtension.SPECIFICATION_DOC);
        factory.registerExtension(FilesystemExtension.NAME, FilesystemExtension::new, FilesystemExtension.SPECIFICATION_DOC);
        factory.registerExtension(MetafileExtension.NAME, MetafileExtension::new, MetafileExtension.SPECIFICATION_DOC);
        factory.registerExtension(ThumbnailExtension.NAME, ThumbnailExtension::new, ThumbnailExtension.SPECIFICATION_DOC);
        factory.registerExtension(TimestampExtension.NAME, TimestampExtension::new, TimestampExtension.SPECIFICATION_DOC);
        factory.registerExtension(MetsExtension.NAME, MetsExtension::new, MetsExtension.SPECIFICATION_DOC);
        factory.registerExtension(IndexerExtension.NAME, IndexerExtension::new, IndexerExtension.SPECIFICATION_DOC);

        return factory;
    }

    /**
     * Creates a new {@link ExtensionFactory} with all built-in, standard, and community extensions registered.
     *
     * @return fully populated extension factory
     */
    public static ExtensionFactory createFactory() {
        return registerAll(ExtensionFactory.create());
    }

    /**
     * Creates a new {@link ExtensionFactory} with configuration parameters, logger, and all extensions registered.
     *
     * @param params external CLI or configuration parameters
     * @param logger OCFL logger
     * @return fully populated extension factory
     */
    public static ExtensionFactory createFactory(Map<String, String> params, OcflLogger logger) {
        return registerAll(ExtensionFactory.create(params, logger));
    }
}
