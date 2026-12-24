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

import org.objectspace.gocfl.extensions.layout0002.FlatDirectStorageLayout0002Config;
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
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Comprehensive tests for all OCFL layout extensions (0002, 0003, 0004, 0006, 0007, 0010, 0011, 0012).
 */
public class StorageLayoutExtensionsTest {

    @Test
    @DisplayName("0002-flat-direct-storage-layout should map identifiers directly")
    public void test0002FlatDirectStorageLayout() throws IOException {
        FlatDirectStorageLayout0002Extension ext = new FlatDirectStorageLayout0002Extension();
        assertThat(ext.getName()).isEqualTo("0002-flat-direct-storage-layout");
        assertThat(ext.buildStorageRootPath(null, "my-obj-123")).isEqualTo("my-obj-123");
        assertThat(ext.buildStorageRootPath(null, "ark:/12345/bcd987")).isEqualTo("ark:/12345/bcd987");

        WritableFileSystem fs = new MemoryFileSystem();
        ext.writeLayout(fs);
        assertThat(FileSystemUtils.readString(fs, "ocfl_layout.json")).contains("0002-flat-direct-storage-layout");
    }

    @Test
    @DisplayName("0003-hash-and-id-n-tuple-storage-layout should match specification test vectors")
    public void test0003HashAndIdNTupleStorageLayout() {
        HashAndIdNTupleStorageLayout0003Config config = new HashAndIdNTupleStorageLayout0003Config(
                HashAndIdNTupleStorageLayout0003Extension.NAME,
                "sha256",
                3,
                3
        );
        HashAndIdNTupleStorageLayout0003Extension ext = new HashAndIdNTupleStorageLayout0003Extension(config);

        // Test vectors from Go / OCFL extension spec
        assertThat(ext.buildStorageRootPath(null, "object-01"))
                .isEqualTo("3c0/ff4/240/object-01");
        assertThat(ext.buildStorageRootPath(null, "..hor/rib:le-$id"))
                .isEqualTo("487/326/d8c/%2e%2ehor%2frib%3ale-%24id");

        // Edge case: tupleSize=0, numberOfTuples=0
        HashAndIdNTupleStorageLayout0003Config config0 = new HashAndIdNTupleStorageLayout0003Config(
                HashAndIdNTupleStorageLayout0003Extension.NAME, "sha256", 0, 0
        );
        HashAndIdNTupleStorageLayout0003Extension ext0 = new HashAndIdNTupleStorageLayout0003Extension(config0);
        assertThat(ext0.buildStorageRootPath(null, "object-01")).isEqualTo("object-01");
        assertThat(ext0.buildStorageRootPath(null, "..hor/rib:le-$id")).isEqualTo("%2e%2ehor%2frib%3ale-%24id");
    }

    @Test
    @DisplayName("0004-hashed-n-tuple-storage-layout should match test vectors for full and short object root")
    public void test0004HashedNTupleStorageLayout() {
        // Full object root (sha256, 3, 3, shortObjectRoot: false)
        HashedNTupleStorageLayout0004Config configFull = new HashedNTupleStorageLayout0004Config(
                HashedNTupleStorageLayout0004Extension.NAME,
                "sha256",
                3,
                3,
                false
        );
        HashedNTupleStorageLayout0004Extension extFull = new HashedNTupleStorageLayout0004Extension(configFull);
        assertThat(extFull.buildStorageRootPath(null, "object-01"))
                .isEqualTo("3c0/ff4/240/3c0ff4240c1e116dba14c7627f2319b58aa3d77606d0d90dfc6161608ac987d4");
        assertThat(extFull.buildStorageRootPath(null, "..hor/rib:le-$id"))
                .isEqualTo("487/326/d8c/487326d8c2a3c0b885e23da1469b4d6671fd4e76978924b4443e9e3c316cda6d");

        // Short object root (md5, 2, 15, shortObjectRoot: true)
        HashedNTupleStorageLayout0004Config configShort = new HashedNTupleStorageLayout0004Config(
                HashedNTupleStorageLayout0004Extension.NAME,
                "md5",
                2,
                15,
                true
        );
        HashedNTupleStorageLayout0004Extension extShort = new HashedNTupleStorageLayout0004Extension(configShort);
        assertThat(extShort.buildStorageRootPath(null, "object-01"))
                .isEqualTo("ff/75/53/44/92/48/5e/ab/b3/9f/86/35/67/28/88/4e");
        assertThat(extShort.buildStorageRootPath(null, "..hor/rib:le-$id"))
                .isEqualTo("08/31/97/66/fb/6c/29/35/dd/17/5b/94/26/77/17/e0");
    }

    @Test
    @DisplayName("0006-flat-omit-prefix-storage-layout should omit prefix up to last delimiter")
    public void test0006FlatOmitPrefixStorageLayout() {
        FlatOmitPrefixStorageLayout0006Config config = new FlatOmitPrefixStorageLayout0006Config(
                FlatOmitPrefixStorageLayout0006Extension.NAME,
                ":"
        );
        FlatOmitPrefixStorageLayout0006Extension ext = new FlatOmitPrefixStorageLayout0006Extension(config);

        assertThat(ext.buildStorageRootPath(null, "namespace:sub:12345")).isEqualTo("12345");
        assertThat(ext.buildStorageRootPath(null, "plain_id")).isEqualTo("plain_id");
    }

    @Test
    @DisplayName("0007-n-tuple-omit-prefix-storage-layout should match test vectors with padding and reverse")
    public void test0007NTupleOmitPrefixStorageLayout() {
        // Case 1: left zero padding, no reverse
        NTupleOmitPrefixStorageLayout0007Config c1 = new NTupleOmitPrefixStorageLayout0007Config(
                NTupleOmitPrefixStorageLayout0007Extension.NAME, ":", 3, 4, "left", false
        );
        NTupleOmitPrefixStorageLayout0007Extension ext1 = new NTupleOmitPrefixStorageLayout0007Extension(c1);
        assertThat(ext1.buildStorageRootPath(null, "edu.sample:285"))
                .isEqualTo("000/000/000/285/000000000285");

        // Case 2: left zero padding, with reverse
        NTupleOmitPrefixStorageLayout0007Config c2 = new NTupleOmitPrefixStorageLayout0007Config(
                NTupleOmitPrefixStorageLayout0007Extension.NAME, ":", 3, 4, "left", true
        );
        NTupleOmitPrefixStorageLayout0007Extension ext2 = new NTupleOmitPrefixStorageLayout0007Extension(c2);
        assertThat(ext2.buildStorageRootPath(null, "edu.sample:285"))
                .isEqualTo("582/000/000/000/000000000285");

        // Case 3: right zero padding, no reverse
        NTupleOmitPrefixStorageLayout0007Config c3 = new NTupleOmitPrefixStorageLayout0007Config(
                NTupleOmitPrefixStorageLayout0007Extension.NAME, ":", 3, 4, "right", false
        );
        NTupleOmitPrefixStorageLayout0007Extension ext3 = new NTupleOmitPrefixStorageLayout0007Extension(c3);
        assertThat(ext3.buildStorageRootPath(null, "edu.sample:000285"))
                .isEqualTo("000/285/000/000/000285000000");

        // Case 4: right zero padding, with reverse
        NTupleOmitPrefixStorageLayout0007Config c4 = new NTupleOmitPrefixStorageLayout0007Config(
                NTupleOmitPrefixStorageLayout0007Extension.NAME, ":", 3, 4, "right", true
        );
        NTupleOmitPrefixStorageLayout0007Extension ext4 = new NTupleOmitPrefixStorageLayout0007Extension(c4);
        assertThat(ext4.buildStorageRootPath(null, "edu.sample:000285"))
                .isEqualTo("000/000/582/000/000285000000");
    }

    @Test
    @DisplayName("0010-differential-n-tuple-omit-prefix-storage-layout should match differential tuple segments")
    public void test0010DifferentialNTupleOmitPrefixStorageLayout() {
        DifferentialNTupleOmitPrefixStorageLayout0010Config config = new DifferentialNTupleOmitPrefixStorageLayout0010Config(
                DifferentialNTupleOmitPrefixStorageLayout0010Extension.NAME,
                ":",
                List.of(2, 4, 2),
                true
        );
        DifferentialNTupleOmitPrefixStorageLayout0010Extension ext = new DifferentialNTupleOmitPrefixStorageLayout0010Extension(config);

        assertThat(ext.buildStorageRootPath(null, "urn:uuid:12345678"))
                .isEqualTo("12/3456/78/12345678");

        // Length mismatch should throw
        assertThatThrownBy(() -> ext.buildStorageRootPath(null, "urn:uuid:short"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("0011-direct-clean-path-layout should sanitize dangerous characters and support UTF encoding")
    public void test0011DirectCleanPathLayout() {
        // UTFEncode = false
        DirectCleanPathLayout0011Config configFalse = new DirectCleanPathLayout0011Config(
                DirectCleanPathLayout0011Extension.NAME,
                32000, 127, "_", " ", false, "md5", "fallback", 2, 1
        );
        DirectCleanPathLayout0011Extension extFalse = new DirectCleanPathLayout0011Extension(configFalse);

        assertThat(extFalse.build("..hor_rib:lé-$id")).isEqualTo("..hor_rib_lé-$id");
        assertThat(extFalse.build("info:fedora/object-01")).isEqualTo("info_fedora/object-01");
        assertThat(extFalse.build("~ info:fedora/-obj#ec@t-\"01 ")).isEqualTo("info_fedora/obj_ec_t-_01");
        assertThat(extFalse.build("/test/ ~/.../blah")).isEqualTo("test/_../blah");

        // UTFEncode = true
        DirectCleanPathLayout0011Config configTrue = new DirectCleanPathLayout0011Config(
                DirectCleanPathLayout0011Extension.NAME,
                32000, 127, "_", " ", true, "sha512", "fallback", 2, 1
        );
        DirectCleanPathLayout0011Extension extTrue = new DirectCleanPathLayout0011Extension(configTrue);

        assertThat(extTrue.build("..hor_rib:lé-$id")).isEqualTo("..hor_rib=u003Alé-$id");
        assertThat(extTrue.build("object=u123a-01")).isEqualTo("object=u003Du123a-01");
        assertThat(extTrue.build("object=u13a-01")).isEqualTo("object=u13a-01");
        assertThat(extTrue.build("info:fedora/object-01")).isEqualTo("info=u003Afedora/object-01");
    }

    @Test
    @DisplayName("0012-hash-and-no-prefix-id-n-tuple-storage-layout should omit multiple prefixes and hash result")
    public void test0012HashAndNoPrefixIdNTupleStorageLayout() {
        HashAndNoPrefixIdNTupleStorageLayout0012Config config = new HashAndNoPrefixIdNTupleStorageLayout0012Config(
                HashAndNoPrefixIdNTupleStorageLayout0012Extension.NAME,
                "sha256",
                3,
                3,
                List.of(":", "/")
        );
        HashAndNoPrefixIdNTupleStorageLayout0012Extension ext = new HashAndNoPrefixIdNTupleStorageLayout0012Extension(config);

        String path = ext.buildStorageRootPath(null, "http://example.org/ns:item-001");
        assertThat(path).endsWith("/item-001");
        assertThat(path.split("/")).hasSize(4); // 3 tuples + leaf
    }

    @Test
    @DisplayName("GocflExtensions should register all 10 numbered extensions and load them dynamically")
    public void testGocflExtensionsRegistrationAndDynamicLoad() throws IOException {
        ExtensionFactory factory = GocflExtensions.createFactory();

        assertThat(factory.getExtensionDocs()).containsKeys(
                "0001-digest-algorithms",
                "0002-flat-direct-storage-layout",
                "0003-hash-and-id-n-tuple-storage-layout",
                "0004-hashed-n-tuple-storage-layout",
                "0006-flat-omit-prefix-storage-layout",
                "0007-n-tuple-omit-prefix-storage-layout",
                "0009-digest-algorithms",
                "0010-differential-n-tuple-omit-prefix-storage-layout",
                "0011-direct-clean-path-layout",
                "0012-hash-and-no-prefix-id-n-tuple-storage-layout"
        );

        // Load 0003 from JSON string
        String json0003 = "{\"extensionName\": \"0003-hash-and-id-n-tuple-storage-layout\", \"digestAlgorithm\": \"sha256\", \"tupleSize\": 2, \"numberOfTuples\": 2}";
        Extension ext0003 = factory.loadExtensionData(json0003, null);
        assertThat(ext0003).isInstanceOf(HashAndIdNTupleStorageLayout0003Extension.class);

        // Load 0011 from JSON string
        String json0011 = "{\"extensionName\": \"0011-direct-clean-path-layout\", \"utfEncode\": true}";
        Extension ext0011 = factory.loadExtensionData(json0011, null);
        assertThat(ext0011).isInstanceOf(DirectCleanPathLayout0011Extension.class);
    }
}
