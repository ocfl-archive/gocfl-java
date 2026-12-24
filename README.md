# gocfl-java

A modern, type-safe Java port of the [`gocfl`](https://github.com/ocfl-archive/gocfl) library and utilities for the **Oxford Common File Layout (OCFL)** specification.

Built for **Java 21+** (compatible with Java 25), `gocfl-java` delivers idiomatic, performant, and reliable OCFL primitives, stream multiplexing utilities, and validation tools.

---

## Architecture & Multi-Module Structure

```mermaid
flowchart TD
    subgraph AppLayer ["Application Layer / Consumer"]
        Examples["gocfl-examples<br/><i>(Lifecycle, Add, Update, Validate)</i>"]
        CLI["gocfl-cli<br/><i>(Picocli Terminal Client)</i>"]
    end

    subgraph CoreModule ["gocfl-core (Core OCFL Engine)"]
        direction TB
        RepoFacade["High-Level Repository Facade<br/><code>org.objectspace.gocfl.ocfl.repository</code>"]
        Facade["Unified Facade & Factories<br/><code>org.objectspace.gocfl.ocfl.factory</code>"]
        Domain["Object & StorageRoot Management<br/><code>org.objectspace.gocfl.ocfl.object</code> & <code>storageroot</code>"]
        Spec["Specification, Inventory & Validation<br/><code>inventory</code>, <code>validation</code>, <code>version</code>, <code>logger</code>"]
        SPI["Extension SPI & Base Extensions<br/><code>org.objectspace.gocfl.ocfl.extension</code>"]
        
        RepoFacade --> Domain
        Facade --> Domain
        Domain --> Spec
        Domain --> SPI
    end

    subgraph ExtModule ["gocfl-extensions"]
        direction TB
        LayoutExt["Storage Layouts<br/><i>(0002, 0003, 0004, 0006, 0007, 0010, 0011, 0012)</i>"]
        DigestExt["Digest & Fixity Algorithms<br/><i>(0001, 0009)</i>"]
    end

    subgraph UtilsModule ["gocfl-utils (Streaming & Concurrency)"]
        direction TB
        CW["ConcurrentWriter<br/><i>(Virtual Threads & Circular Pipes)</i>"]
        CS["Multi-Hash Checksum<br/><i>(Streaming Digests & Verification)</i>"]
    end

    Examples --> CoreModule
    Examples -.-> UtilsModule
    CLI --> CoreModule
    CLI --> ExtModule
    CLI -.-> UtilsModule
    ExtModule --> SPI
    CoreModule --> UtilsModule
    ExtModule --> UtilsModule

    %% Styling
    classDef core fill:#2b4c7e,stroke:#4a90e2,stroke-width:2px,color:#ffffff;
    classDef utils fill:#2d6a4f,stroke:#52b788,stroke-width:2px,color:#ffffff;
    classDef ext fill:#6c584c,stroke:#a98467,stroke-width:2px,color:#ffffff;
    classDef app fill:#495057,stroke:#6c757d,stroke-width:2px,color:#ffffff;

    class RepoFacade,Facade,Domain,Spec,SPI core;
    class CW,CS utils;
    class LayoutExt,DigestExt ext;
    class Examples,CLI app;
```

---

## Modules & Detailed Documentation

### `gocfl-core`
The core OCFL specification engine and domain models.

| Package | Description | Documentation |
|---|---|---|
| **`org.objectspace.gocfl.ocfl`** | High-level orchestration facade and convenience one-liners for loading, initializing, validating, extracting, and version detection. | [**gocfl-core/docs/ocfl.md**](gocfl-core/docs/ocfl.md) |
| **`org.objectspace.gocfl.ocfl.repository`** | High-level repository abstraction (modeled after `ocfl-java`, optional DX facade) for ingesting, updating, reading, streaming, and validating OCFL objects. | [**gocfl-core/docs/repository.md**](gocfl-core/docs/repository.md) |
| **`org.objectspace.gocfl.ocfl.lock`** | Distributed locking & clustering framework: Virtual Thread `InMemoryObjectLock`, SQL Lease `DbObjectLock` (Postgres, MariaDB, H2, SQLite, Oracle), and `RedisObjectLock`. | [**gocfl-core/docs/lock.md**](gocfl-core/docs/lock.md) |
| **`org.objectspace.gocfl.ocfl.cache`** | High-performance inventory caching: Virtual-Thread-safe LRU/TTL `InMemoryInventoryCache` and cluster-wide `RedisInventoryCache`. | [**gocfl-core/docs/cache.md**](gocfl-core/docs/cache.md) |
| **`org.objectspace.gocfl.ocfl.metadata`** | Cloud-consistency and metadata index layer: transactional `DbObjectMetadataStore` (SQL) and `InMemoryObjectMetadataStore` for fast O(1) lookups and streaming. | [**gocfl-core/docs/cache.md**](gocfl-core/docs/cache.md) |
| **`org.objectspace.gocfl.ocfl.version`** | OCFL version management (`1.0`, `1.1`, and prepared draft fragments for `2.0`), Namaste filename generation/extraction, version comparisons, and embedded specifications. | [**gocfl-core/docs/version.md**](gocfl-core/docs/version.md) |
| **`org.objectspace.gocfl.ocfl.validation`** | OCFL validation error & warning codes (`E000`–`E112`, `W000`–`W016`), immutable error instances, dynamic JSON error catalogs, and status collectors. | [**gocfl-core/docs/validation.md**](gocfl-core/docs/validation.md) |
| **`org.objectspace.gocfl.ocfl.inventory`** | OCFL Inventory (`inventory.json`) representation, Version history, Manifest, State, Fixity blocks, cryptographic digests, and metadata obfuscation. | [**gocfl-core/docs/inventory.md**](gocfl-core/docs/inventory.md) |
| **`org.objectspace.gocfl.ocfl.logger`** | Structured OCFL logging based on SLF4J 2.0+ Fluent API, contextual key-value pairs, specification version tracking, and integrated validation status collection. | [**gocfl-core/docs/logger.md**](gocfl-core/docs/logger.md) |
| **`org.objectspace.gocfl.ocfl.extension`** | OCFL extension framework / SPI, hook definitions, and `filesystem-java` helpers (`FileSystemUtils` for `ReadOnlyFileSystem` / `WritableFileSystem`). | [**gocfl-core/docs/extension.md**](gocfl-core/docs/extension.md) |
| **`org.objectspace.gocfl.extensions`** | Base extension implementations: `org.objectspace.gocfl.extensions.initial` (`initial`) and `org.objectspace.gocfl.extensions.manager` (`NNNN-gocfl-extension-manager`). | [**gocfl-core/docs/extension.md**](gocfl-core/docs/extension.md) |
| **`org.objectspace.gocfl.ocfl.storageroot`** | Storage Root management, root conformance declarations, layout path mapping, and recursive object folder discovery. | [**gocfl-core/docs/storageroot.md**](gocfl-core/docs/storageroot.md) |
| **`org.objectspace.gocfl.ocfl.object`** | OCFL Object lifecycle, version mutation (`VersionWriter`), multi-hash streaming with `gocfl-utils`, extraction, and validation. | [**gocfl-core/docs/object.md**](gocfl-core/docs/object.md) |
| **`org.objectspace.gocfl.ocfl.factory`** | Unified Factory architecture combining object, inventory, storage root, and extension factories across OCFL specification versions (`1.0`, `1.1`, and prepared `2.0` stubs). | [**gocfl-core/docs/factory.md**](gocfl-core/docs/factory.md) |
| **Integration Tests** | Comprehensive test suites: Multi-version lifecycle, hierarchy discovery, fixity streaming, fault injection, `MemoryFileSystem` virtual FS, and Java 21 concurrency. | [**gocfl-core/docs/integration_tests.md**](gocfl-core/docs/integration_tests.md) |

### `gocfl-utils`
High-throughput concurrent streaming and cryptographic checksum utilities.

| Package | Description | Documentation |
|---|---|---|
| **`org.objectspace.gocfl.utils.concurrentwriter`** | Concurrent fan-out stream dispatcher backed by Java 21 Virtual Threads and non-blocking circular pipes for parallel stream consumption. | [**gocfl-utils/docs/concurrentwriter.md**](gocfl-utils/docs/concurrentwriter.md) |
| **`org.objectspace.gocfl.utils.checksum`** | Stream-oriented multi-hash digest computation (SHA-512, SHA-256, MD5, Blake2b, Size), stream copy with checksums, and constant-time verification. | [**gocfl-utils/docs/checksum.md**](gocfl-utils/docs/checksum.md) |

### `gocfl-extensions`
Standard and community-registered extensions for OCFL storage layouts, fixities, and path sanitization.

| Extension | Hook | Description | Documentation |
|---|---|---|---|
| **`0001-digest-algorithms`** | `ExtensionFixityDigest` | Blake2b (160, 256, 384) & SHA algorithms for fixities. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0002-flat-direct-storage-layout`** | `ExtensionStorageRootPath` | Direct 1:1 mapping of identifiers to storage paths. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0003-hash-and-id-n-tuple-storage-layout`** | `ExtensionStorageRootPath` | Hashed N-tuple tree with escaped ID leaf directory. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0004-hashed-n-tuple-storage-layout`** | `ExtensionStorageRootPath` | Pure hashed N-tuple storage hierarchy. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0006-flat-omit-prefix-storage-layout`** | `ExtensionStorageRootPath` | Flat layout omitting ID prefixes before delimiter. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0007-n-tuple-omit-prefix-storage-layout`** | `ExtensionStorageRootPath` | Pairtree hierarchy from prefix-omitted IDs with padding. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0009-digest-algorithms`** | `ExtensionFixityDigest` | Extended fixity digest catalog (Blake2b, MD5, SHA, Size). | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0010-differential-n-tuple-omit-prefix-storage-layout`** | `ExtensionStorageRootPath` | Storage root hierarchy with differential tuple lengths. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0011-direct-clean-path-layout`** | `ExtensionStorageRootPath` | Dangerous character sanitization & `=uXXXX` UTF encoding. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |
| **`0012-hash-and-no-prefix-id-n-tuple-storage-layout`** | `ExtensionStorageRootPath` | Multi-delimiter prefix omission & hashed N-tuples. | [**gocfl-extensions/docs/extensions.md**](gocfl-extensions/docs/extensions.md) |

### `gocfl-cli`
Modern Picocli-based command-line interface for OCFL storage roots, objects, and lifecycle commands.

| Command | Description | Documentation |
|---|---|---|
| **`init`** | Initializes an empty OCFL storage root (`0=ocfl_1.x`) with version and digest configuration. | [**gocfl-cli/docs/cli.md**](gocfl-cli/docs/cli.md) |
| **`add`** | Adds a new object to an existing OCFL storage root (`v1`) with commit metadata and fixity hashes. | [**gocfl-cli/docs/cli.md**](gocfl-cli/docs/cli.md) |
| **`initconfig`** | Initializes GOCFL user configuration (`~/gocfl/gocfl.toml`) and extracts extension templates. | [**gocfl-cli/docs/cli.md**](gocfl-cli/docs/cli.md) |
| **CLI Architecture** | Picocli subcommands, TOML config resolution, option parsing, and programmatic usage. | [**gocfl-cli/docs/cli.md**](gocfl-cli/docs/cli.md) |

### `gocfl-examples`
Runnable examples and walkthroughs for OCFL operations and lifecycles.

| Example Class | Corresponds to Go | Documentation |
|---|---|---|
| **`StorageRootInitExample`** | `storageroot_init` | [**gocfl-examples/docs/examples.md**](gocfl-examples/docs/examples.md) |
| **`ObjectAddExample`** | `object_add` | [**gocfl-examples/docs/examples.md**](gocfl-examples/docs/examples.md) |
| **`ObjectUpdateExample`** | `object_upd` | [**gocfl-examples/docs/examples.md**](gocfl-examples/docs/examples.md) |
| **`ObjectValidateExample`** | `object_validate` | [**gocfl-examples/docs/examples.md**](gocfl-examples/docs/examples.md) |
| **`ObjectExtractExample`** | `object_extract` | [**gocfl-examples/docs/examples.md**](gocfl-examples/docs/examples.md) |
| **`ObjectMetadataExample`** | `object_metadata` | [**gocfl-examples/docs/examples.md**](gocfl-examples/docs/examples.md) |
| **`FullLifecycleCreateExample`** | `create` | [**gocfl-examples/docs/examples.md**](gocfl-examples/docs/examples.md) |

---

## Quick Start

### 1. High-Level Facade (`gocfl-core`)

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import java.nio.file.Path;

// 1. Load an object with automatic OCFL version detection
OcflObject object = Ocfl.loadObject(Path.of("/data/storage/obj-01"));

// 2. Validate object structure, manifests, and fixity checksums
ValidationStatus status = Ocfl.validateObject(Path.of("/data/storage/obj-01"));
if (status.isValid()) {
    System.out.println("Object is valid!");
}

// 3. Initialize a new OCFL object
OcflObject newObj = Ocfl.initObject(Path.of("/data/storage/obj-02"), "ark:/12345/bcd987", DigestAlgorithm.SHA512);
```

---

### 2. Concurrent Multi-Hash Streaming (`gocfl-utils`)

```java
import org.objectspace.gocfl.utils.checksum.*;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Map;

List<DigestAlgorithm> algorithms = List.of(
        DigestAlgorithm.SHA512,
        DigestAlgorithm.SHA256,
        DigestAlgorithm.MD5,
        DigestAlgorithm.SIZE
);

try (ChecksumOutputStream cos = ChecksumOutputStream.of(algorithms, new FileOutputStream("object-content.bin"))) {
    // Write data once - SHA-512, SHA-256, MD5, and size are computed concurrently in virtual threads
    cos.write(payloadBytes);
    cos.flush();
}

Map<DigestAlgorithm, String> checksums = cos.getChecksums();
System.out.println("SHA-512: " + checksums.get(DigestAlgorithm.SHA512));
System.out.println("Byte Size: " + checksums.get(DigestAlgorithm.SIZE));
```

---

### 2. Working with OCFL Versions (`gocfl-core`)

```java
import org.objectspace.gocfl.ocfl.version.OcflVersion;

// Parse or look up OCFL version
OcflVersion version = OcflVersion.from("1.1");

// Compare versions
if (version.isAtLeast(OcflVersion.V1_0)) {
    System.out.println("Meets OCFL 1.0 minimum");
}

// Generate Namaste declaration file names
String namaste = version.getStorageRootNamasteFileName(); // "0=ocfl_1.1"

// Access official specification text
String spec11 = OcflVersion.OCFL_SPEC_1_1;
```

---

### 3. Validating and Reporting Issues (`gocfl-core`)

```java
import org.objectspace.gocfl.ocfl.validation.*;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

// Instantiate and enrich a validation error
ValidationError error = ValidationErrors.getValidationError(OcflVersion.V1_1, ErrorCode.E001)
        .appendContext("object root")
        .appendDescription("Missing mandatory 0=ocfl_object_1.1 file");

// Collect issues in a thread-safe status collector
ValidationStatus status = new ValidationStatus();
status.add(error);

if (!status.isValid()) {
    System.err.println("Validation failed with " + status.getErrors().size() + " error(s)");
}
```

---

### 4. Instantiating via Unified Factory (`gocfl-core`)

```java
import org.objectspace.gocfl.ocfl.factory.*;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

// Create unified factory for OCFL 1.1
FactoryObject objectFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1);

// Instantiate uninitialized object bound to version factory
OcflObject object = objectFactory.newObject();

// Or instantiate directly via convenience facade
OcflObject quickObject = OcflFactory.createObject();
```

---

## Building & Verification

Ensure **JDK 21+** is installed:

```powershell
# Run all unit tests across all modules
.\mvnw.cmd clean test

# Build and package all module JARs
.\mvnw.cmd clean package
```

---

## License & Credits

This project is licensed under the [Apache License 2.0](LICENSE).
Copyright 2026 University Library Basel.

### Acknowledgements & Origins
`gocfl-java` is a modern Java port based on the original Go implementation [`gocfl`](https://github.com/ocfl-archive/gocfl) created and maintained by **Juergen Enge** ([University Library Basel](https://ub.unibas.ch)).
