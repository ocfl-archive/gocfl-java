# High-Level Orchestration Facade (`org.objectspace.gocfl.ocfl`)

The `org.objectspace.gocfl.ocfl` package provides the central, high-level entry point and orchestration facade for the `gocfl-java` library. It mirrors the top-level functions found in `pkg/ocfl` in the Go [`gocfl`](https://github.com/ocfl-archive/gocfl) implementation, allowing developers to perform common Oxford Common File Layout (OCFL) operations—such as loading, initializing, validating, extracting, and version detection—with clean, one-line method calls.

---

## Architecture Overview

```mermaid
graph TD
    Client["Client Code / Service / CLI"] --> OcflFacade["org.objectspace.gocfl.ocfl.Ocfl<br/>(High-Level Facade)"]

    subgraph "High-Level Actions"
        OcflFacade -->|Auto-Detect Version| VD["Version Detection<br/>(Namaste & Fallbacks)"]
        OcflFacade -->|Instantiate Unified Factories| FACT["OcflFactory<br/>(FactoryObject / FactoryStorageRoot)"]
        OcflFacade -->|Load & Initialize| LIFECYCLE["Object & Storage Root Lifecycle<br/>(Loader & Initializer)"]
        OcflFacade -->|Validate Objects| VAL["Structural & Fixity Validation<br/>(Validator)"]
        OcflFacade -->|Extract Content & Metadata| EXT["Extraction Engine<br/>(Extractor & Metadata)"]
    end

    subgraph "Virtual File Systems & I/O"
        LIFECYCLE --> EFS["ReadOnlyFileSystem / WritableFileSystem<br/>(filesystem-java: Local / S3 / Memory)"]
        EXT --> EFS
    end

    subgraph "Logging & Diagnostics"
        VAL --> LOG["OcflLogger<br/>(SLF4J 2.0+ Fluent Logger)"]
        LIFECYCLE --> LOG
    end
```

---

## Key Operations & Methods

### 1. Version Detection (`detectObjectVersion`, `detectStorageRootVersion`)

Automatically identifies the OCFL specification version (`1.0`, `1.1`, or prepared `2.0` draft stubs) of an object or storage root by scanning for Namaste conformance files (`0=ocfl_object_1.x` / `0=ocfl_1.x`):

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.nio.file.Path;
import java.util.Optional;

// Detect object version from disk path
Optional<OcflVersion> objVersion = Ocfl.detectObjectVersion(Path.of("/data/storage/object-01"));
objVersion.ifPresent(v -> System.out.println("Object OCFL Version: " + v.getVersionString()));

// Detect storage root version
Optional<OcflVersion> rootVersion = Ocfl.detectStorageRootVersion(Path.of("/data/storage"));
```

---

### 2. Loading Objects & Storage Roots (`loadObject`, `loadStorageRoot`)

Loads an existing OCFL entity from local disk, S3, or any `ReadOnlyFileSystem` backend with automatic version detection and extension resolution:

```mermaid
sequenceDiagram
    autonumber
    actor App as Client Application
    participant Ocfl as Ocfl Facade
    participant Namaste as Version Detector
    participant Factory as OcflFactory
    participant Obj as OcflObject
    participant Loader as DefaultObjectLoader

    App->>Ocfl: Ocfl.loadObject(Path.of("/data/obj1"))
    Ocfl->>Namaste: detectObjectVersion(fs)
    Namaste-->>Ocfl: Optional[V1_1]
    Ocfl->>Factory: createObjectFactory(V1_1, extFactory, logger)
    Factory-->>Ocfl: FactoryObject instance
    Ocfl->>Factory: newObject()
    Factory-->>Ocfl: OcflObjectV11 instance
    Ocfl->>Obj: getLoader()
    Obj-->>Loader: Loader instance
    Ocfl->>Loader: loader.load()
    Loader->>Loader: Read extensions/ & inventory.json
    Loader-->>Ocfl: loaded
    Ocfl-->>App: OcflObject (ready for query/update)
```

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import java.nio.file.Path;

// Load an existing object with 1 line
OcflObject object = Ocfl.loadObject(Path.of("/data/storage/obj-01"));
System.out.println("Loaded ID: " + object.getId() + ", Head: " + object.getInventory().getHead());

// Load an existing storage root
StorageRoot storageRoot = Ocfl.loadStorageRoot(Path.of("/data/storage"));
```

---

### 3. Initializing Objects & Storage Roots (`initObject`, `initStorageRoot`)

Bootstraps new OCFL storage structures with appropriate Namaste declarations, default digest algorithms (e.g. SHA-512), and active extensions:

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.nio.file.Path;

// Initialize a new OCFL 1.1 Storage Root
StorageRoot root = Ocfl.initStorageRoot(
        Path.of("/data/new-storage"),
        OcflVersion.V1_1,
        DigestAlgorithm.SHA512
);

// Initialize a new OCFL 1.1 Object
OcflObject newObj = Ocfl.initObject(
        Path.of("/data/new-storage/obj-01"),
        "ark:/12345/bcd987",
        DigestAlgorithm.SHA512
);
```

---

### 4. Validating Objects (`validateObject`)

Validates root Namaste declarations, directory constraints, inventory manifests, version sequences, and cryptographic file fixities:

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import java.nio.file.Path;

// Validate object on disk
ValidationStatus status = Ocfl.validateObject(Path.of("/data/storage/obj-01"));

if (status.isValid()) {
    System.out.println("Object is 100% compliant with OCFL specification.");
} else {
    System.err.println("Validation failed with " + status.getErrors().size() + " error(s):");
    status.getErrors().forEach(err -> System.err.println("- " + err.getCode() + ": " + err.getMessage()));
}
```

---

### 5. Extracting Content & Metadata (`extract`, `extractMetadata`)

Extracts version states and files to target directory trees, or extracts flattened, queryable metadata structures:

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import java.nio.file.Path;

// 1. Extract latest version snapshot to an export folder
Ocfl.extract(
        Path.of("/data/storage/obj-01"),
        Path.of("/data/exports/obj-01-latest"),
        VersionNumber.LATEST,
        true,       // withManifest
        "content",  // area
        OcflLogger.nop()
);

// 2. Extract specific version (e.g. v1)
Ocfl.extract(
        Path.of("/data/storage/obj-01"),
        Path.of("/data/exports/obj-01-v1"),
        VersionNumber.of(1),
        false,
        "content",
        OcflLogger.nop()
);

// 3. Extract flat metadata summary
Metadata metadata = Ocfl.extractMetadata(Path.of("/data/storage/obj-01"));
System.out.println("Object ID: " + metadata.getId());
System.out.println("Head Version: " + metadata.getHead());
metadata.getVersions().forEach((vName, vMeta) -> {
    System.out.println("Version " + vName + " by " + vMeta.getUserName() + " on " + vMeta.getCreated());
});
```

---

### 6. Working with Virtual In-Memory Filesystems

Every `Ocfl` method accepts `ReadOnlyFileSystem` / `WritableFileSystem` instances from `filesystem-java` (for example `MemoryFileSystem` from `filesystem-memory` in tests or ephemeral workflows):

```java
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.nio.charset.StandardCharsets;

try (WritableFileSystem memFS = new MemoryFileSystem()) {
    // 1. Initialize object in memory
    OcflObject obj = Ocfl.initObject(memFS, OcflVersion.V1_1, "mem-obj01", DigestAlgorithm.SHA512, null, null, null);

    // 2. Add files and commit v1
    try (VersionWriter writer = obj.startUpdate("Initial version", "Alice", "alice@example.com", false)) {
        writer.addData("Hello Memory!".getBytes(StandardCharsets.UTF_8), "notes.txt", true, "", false, false);
    }

    // 3. Validate
    var status = Ocfl.validateObject(memFS, null, null);
    assert status.isValid();
}
```

---

### 7. High-Level Repository Facade (`repository`, `createRepository`)

For applications seeking an intuitive repository abstraction modeled after `ocfl-java` (with convenient `putObject`, `updateObject`, `readFile`, and `validateRepository` methods), the `Ocfl` facade provides one-line factories:

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.nio.file.Path;

// Open an existing repository
OcflRepository repo = Ocfl.repository(Path.of("/data/storage"));

// Or bootstrap a new repository
OcflRepository newRepo = Ocfl.createRepository(
        Path.of("/data/new-storage"),
        OcflVersion.V1_1,
        DigestAlgorithm.SHA512
);

// Ingest object with 1 line
repo.putObject("ark:/12345/d1234", Path.of("/data/upload"), VersionInfo.of("Initial commit"));
```

For full details on the optional repository facade, see [**High-Level Repository Facade Documentation (`repository.md`)**](repository.md).
