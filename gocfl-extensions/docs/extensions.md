# OCFL Numbered & Community Extensions (`gocfl-extensions`)

The `gocfl-extensions` module (`org.objectspace.gocfl.extensions`) provides modern Java implementations of standard and community-registered extensions for the **Oxford Common File Layout (OCFL)** specification.

It builds directly on the SPI and lifecycle hooks defined in `gocfl-core` (`org.objectspace.gocfl.ocfl.extension`) and is 100% interoperable with the Go `gocfl-extensions` repository.

---

## Architectural Overview

```mermaid
graph TD
    subgraph "gocfl-core (Framework / SPI)"
        EXT["«interface» Extension"]
        HOOK_SR["«interface» ExtensionStorageRootPath"]
        HOOK_FIX["«interface» ExtensionFixityDigest"]
        HOOK_CONT["«interface» ExtensionObjectContentPath"]
        FACT["ExtensionFactory"]
    end

    subgraph "gocfl-extensions (Numbered Extensions)"
        E0001["0001-digest-algorithms<br/>(Blake2b, SHA512, SHA256)"]
        E0002["0002-flat-direct-storage-layout<br/>(Direct 1:1 ID Mapping)"]
        E0003["0003-hash-and-id-n-tuple-storage-layout<br/>(Hashed N-Tuple with Encapsulation)"]
        E0004["0004-hashed-n-tuple-storage-layout<br/>(Hashed N-Tuple Pure)"]
        E0006["0006-flat-omit-prefix-storage-layout<br/>(Flat with Prefix Omission)"]
        E0007["0007-n-tuple-omit-prefix-storage-layout<br/>(N-Tuple with Prefix Omission & Padding)"]
        E0009["0009-digest-algorithms<br/>(Extended Fixity Digests & Size)"]
        E0010["0010-differential-n-tuple-omit-prefix-storage-layout<br/>(Differential Tuple Sizes)"]
        E0011["0011-direct-clean-path-layout<br/>(Dangerous Character Sanitization & UTF Encode)"]
        E0012["0012-hash-and-no-prefix-id-n-tuple-storage-layout<br/>(Multi-Delimiter Prefix Omission & Hash)"]
        REG["GocflExtensions<br/>(Central Registry Helper)"]
    end

    E0001 -.->|implements| EXT
    E0001 -.->|implements| HOOK_FIX
    E0009 -.->|implements| HOOK_FIX

    E0002 -.->|implements| HOOK_SR
    E0003 -.->|implements| HOOK_SR
    E0004 -.->|implements| HOOK_SR
    E0006 -.->|implements| HOOK_SR
    E0007 -.->|implements| HOOK_SR
    E0010 -.->|implements| HOOK_SR
    E0011 -.->|implements| HOOK_SR
    E0011 -.->|implements| HOOK_CONT
    E0012 -.->|implements| HOOK_SR

    REG -->|registers into| FACT
```

---

## Extension Catalog

| Extension Name | Package | Primary Hook | Description |
| :--- | :--- | :--- | :--- |
| **`0001-digest-algorithms`** | `org.objectspace.gocfl.extensions.digest0001` | `ExtensionFixityDigest` | Registers Blake2b (160, 256, 384) and SHA (512, 256) for fixity blocks. |
| **`0002-flat-direct-storage-layout`** | `org.objectspace.gocfl.extensions.layout0002` | `ExtensionStorageRootPath` | Direct 1:1 mapping of object identifiers to storage paths without transformation. |
| **`0003-hash-and-id-n-tuple-storage-layout`** | `org.objectspace.gocfl.extensions.layout0003` | `ExtensionStorageRootPath` | Hashed truncated N-tuple tree with an escaped object identifier encapsulating leaf directory. |
| **`0004-hashed-n-tuple-storage-layout`** | `org.objectspace.gocfl.extensions.layout0004` | `ExtensionStorageRootPath` | Pure hashed N-tuple storage hierarchy with full or short object root directories. |
| **`0006-flat-omit-prefix-storage-layout`** | `org.objectspace.gocfl.extensions.layout0006` | `ExtensionStorageRootPath` | Removes identifier prefixes preceding the right-most delimiter (e.g. `:`). |
| **`0007-n-tuple-omit-prefix-storage-layout`** | `org.objectspace.gocfl.extensions.layout0007` | `ExtensionStorageRootPath` | Pairtree-like hierarchy from prefix-omitted IDs with zero-padding and reverse options. |
| **`0009-digest-algorithms`** | `org.objectspace.gocfl.extensions.digest0009` | `ExtensionFixityDigest` | Comprehensive digest catalog: Blake2b (160..512), MD5, SHA-512, SHA-256, SHA-1, Size. |
| **`0010-differential-n-tuple-omit-prefix-storage-layout`** | `org.objectspace.gocfl.extensions.layout0010` | `ExtensionStorageRootPath` | Supports identifiers with heterogeneous segment lengths (e.g. `[2, 4, 2]`). |
| **`0011-direct-clean-path-layout`** | `org.objectspace.gocfl.extensions.layout0011` | `ExtensionStorageRootPath`, `ExtensionObjectContentPath` | Sanitizes dangerous filesystem characters or encodes them into `=uXXXX` hex format. |
| **`0012-hash-and-no-prefix-id-n-tuple-storage-layout`** | `org.objectspace.gocfl.extensions.layout0012` | `ExtensionStorageRootPath` | Omission across multiple delimiters (e.g. `:`, `/`) and hashing of the non-prefixed ID. |

---

## Community Extensions (`NNNN-*`) & CLI Parameters

| Extension Name | Primary Hooks | CLI Flag (`ExternalParam`) | TOML Config (`[extension.<name>]`) | Description |
| :--- | :--- | :--- | :--- | :--- |
| **`NNNN-metafile`** | `ExtensionObjectChange` | `--ext-NNNN-metafile-source=<url\|path>`<br/>`--ext-NNNN-metafile-target=<dir>` | `source = "..."`<br/>`target = "..."` | Fetches external metadata JSON (e.g. `info.json`), validates against schema, and embeds in object or extracts to disk. |
| **`NNNN-mets`** | `ExtensionObjectChange` | `--ext-NNNN-mets-descriptive-metadata=<ref>` | `descriptive-metadata = "..."` | Generates hierarchical METS XML manifests and maps descriptive metadata. |
| **`NNNN-timestamp`** | `ExtensionMetadata` | `--ext-NNNN-timestamp-tsa=<url>` | `tsa = "..."` | Generates cryptographic RFC 3161 timestamps for `inventory.json`. |
| **`NNNN-content-subpath`** | `ExtensionObjectContentPath` | `--ext-NNNN-content-subpath-area=<area>` | `area = "..."` | Maps version content into area-specific subdirectories (e.g. `v1/content/data/...`). |
| **`NNNN-filesystem`** | `ExtensionObjectChange` | *(none)* | *(config.json)* | Stores source filesystem metadata (POSIX permissions, mtime, atime) in an extension file. |
| **`NNNN-indexer`** | `ExtensionObjectChange` | *(none)* | *(config.json)* | Builds indexed metadata representations for fast search and aggregation. |
| **`NNNN-thumbnail`** | `ExtensionObjectChange` | *(none)* | *(config.json)* | Manages thumbnail images for visual digital object previews. |

---

## Usage Examples

### 1. Registering All Extensions with the ExtensionFactory

```java
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;

// Create a factory pre-populated with initial, gocfl-manager, and all 10 numbered extensions:
ExtensionFactory factory = GocflExtensions.createFactory();

// Dynamically load any extension from config.json or JSON strings:
String configJson = """
    {
      "extensionName": "0003-hash-and-id-n-tuple-storage-layout",
      "digestAlgorithm": "sha256",
      "tupleSize": 3,
      "numberOfTuples": 3
    }
    """;
Extension ext = factory.loadExtensionData(configJson, null);
```

### 2. Using Storage Layout Extensions Programmatically

```java
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Config;
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Extension;

HashAndIdNTupleStorageLayout0003Config config = new HashAndIdNTupleStorageLayout0003Config(
    HashAndIdNTupleStorageLayout0003Extension.NAME,
    "sha256",
    3,
    3
);
HashAndIdNTupleStorageLayout0003Extension layout = new HashAndIdNTupleStorageLayout0003Extension(config);

String storagePath = layout.buildStorageRootPath(null, "..hor/rib:le-$id");
// Output: "487/326/d8c/%2e%2ehor%2frib%3ale-%24id"
```

### 3. Direct Clean Path Layout (0011)

```java
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Config;
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Extension;

DirectCleanPathLayout0011Config config = new DirectCleanPathLayout0011Config(
    DirectCleanPathLayout0011Extension.NAME,
    32000, 127, "_", " ", false, "md5", "fallback", 2, 1
);
DirectCleanPathLayout0011Extension cleanLayout = new DirectCleanPathLayout0011Extension(config);

String clean = cleanLayout.build("~ info:fedora/-obj#ec@t-\"01 ");
// Output: "info_fedora/obj_ec_t-_01"
```

---

## Embedded Specifications

All original specification documents are embedded in the module's JAR under `org/objectspace/gocfl/extensions/specs/` and accessible at runtime via `Extension.SPECIFICATION_DOC` or `ExtensionFactory.getExtensionDocs()`.
