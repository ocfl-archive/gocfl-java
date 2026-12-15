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

import org.objectspace.gocfl.extensions.digest0001.DigestAlgorithms0001Extension;
import org.objectspace.gocfl.extensions.digest0009.DigestAlgorithms0009Extension;
import org.objectspace.gocfl.extensions.layout0002.FlatDirectStorageLayout0002Extension;
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Config;
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Extension;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Config;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Extension;
import org.objectspace.gocfl.extensions.layout0006.FlatOmitPrefixStorageLayout0006Config;
import org.objectspace.gocfl.extensions.layout0006.FlatOmitPrefixStorageLayout0006Extension;
import org.objectspace.gocfl.extensions.layout0007.NTupleOmitPrefixStorageLayout0007Config;
import org.objectspace.gocfl.extensions.layout0007.NTupleOmitPrefixStorageLayout0007Extension;
import org.objectspace.gocfl.extensions.layout0010.DifferentialNTupleOmitPrefixStorageLayout0010Config;
import org.objectspace.gocfl.extensions.layout0010.DifferentialNTupleOmitPrefixStorageLayout0010Extension;
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Config;
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Extension;
import org.objectspace.gocfl.extensions.layout0012.HashAndNoPrefixIdNTupleStorageLayout0012Config;
import org.objectspace.gocfl.extensions.layout0012.HashAndNoPrefixIdNTupleStorageLayout0012Extension;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionFixityDigest;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link DigestAlgorithms0001Extension} and {@link DigestAlgorithms0009Extension}.
 */
public class DigestAlgorithmsExtensionsTest {

    @Test
    @DisplayName("0001-digest-algorithms should provide expected fixity algorithms")
    public void test0001DigestAlgorithms() {
        DigestAlgorithms0001Extension ext = new DigestAlgorithms0001Extension();
        assertThat(ext.getName()).isEqualTo("0001-digest-algorithms");
        assertThat(ext.isRegistered()).isTrue();
        assertThat(DigestAlgorithms0001Extension.SPECIFICATION_DOC).isNotEmpty();

        List<DigestAlgorithm> digests = ext.getFixityDigests();
        assertThat(digests).containsExactly(
                DigestAlgorithm.BLAKE2B_160,
                DigestAlgorithm.BLAKE2B_256,
                DigestAlgorithm.BLAKE2B_384,
                DigestAlgorithm.SHA512,
                DigestAlgorithm.SHA256
        );
    }

    @Test
    @DisplayName("0009-digest-algorithms should provide expected fixity algorithms")
    public void test0009DigestAlgorithms() {
        DigestAlgorithms0009Extension ext = new DigestAlgorithms0009Extension();
        assertThat(ext.getName()).isEqualTo("0009-digest-algorithms");
        assertThat(ext.isRegistered()).isTrue();
        assertThat(DigestAlgorithms0009Extension.SPECIFICATION_DOC).isNotEmpty();

        List<DigestAlgorithm> digests = ext.getFixityDigests();
        assertThat(digests).containsExactly(
                DigestAlgorithm.BLAKE2B_160,
                DigestAlgorithm.BLAKE2B_256,
                DigestAlgorithm.BLAKE2B_384,
                DigestAlgorithm.BLAKE2B_512,
                DigestAlgorithm.MD5,
                DigestAlgorithm.SHA512,
                DigestAlgorithm.SHA256,
                DigestAlgorithm.SHA1,
                DigestAlgorithm.SIZE
        );
    }
}
