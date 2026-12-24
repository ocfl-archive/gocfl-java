# High-Level Repository Facade (`org.objectspace.gocfl.ocfl.repository`)

The `org.objectspace.gocfl.ocfl.repository` package provides an intuitive, high-level developer abstraction for managing Oxford Common File Layout (OCFL) storage roots and objects.

---

## Background & Philosophy: Modeled After `ocfl-java`

In standard `gocfl-core` usage, applications interact directly with low-level specification primitives such as `StorageRoot`, `OcflObject`, `VersionWriter`, and `Extractor`. While this fine-grained architecture gives total control over lifecycle hooks and streaming pipelines, applications often benefit from a unified, high-level interface for everyday operations (ingest, updates, reading, validation, purging).

To provide a familiar and delightful Developer Experience (DX), **`OcflRepository` is deliberately modeled after the repository abstraction of the reference [`OCFL/ocfl-java`](https://github.com/OCFL/ocfl-java) library.**

```mermaid
flowchart TD
    subgraph AppLayer ["Application / Service Layer"]
        App["Your Application / Digital Archive Service"]
    end

    subgraph GocflStyles ["gocfl-core Interaction Styles"]
        direction TB
        subgraph OptionA ["Option A: High-Level Repository Facade (Inspired by ocfl-java)"]
            RepoFacade["<b>OcflRepository</b><br/><code>org.objectspace.gocfl.ocfl.repository</code>"]
            Updater["<b>ObjectUpdater</b><br/><i>(Granular mutation staging)</i>"]
            Details["<b>ObjectDetails / VersionDetail</b><br/><i>(Query & history descriptors)</i>"]
            RepoFacade --> Updater
            RepoFacade --> Details
        end

        subgraph OptionB ["Option B: Direct Low-Level Specification Primitives"]
            SR["<b>StorageRoot</b><br/><i>(Layouts, folder discovery)</i>"]
            OBJ["<b>OcflObject</b><br/><i>(Loader, Initializer)</i>"]
            VW["<b>VersionWriter</b><br/><i>(Streaming ingest, fixities)</i>"]
            EXT["<b>Extractor</b><br/><i>(Exporting snapshots)</i>"]
            SR --> OBJ
            OBJ --> VW
            OBJ --> EXT
        end
    end

    subgraph StorageInfra ["Storage & Streaming Infrastructure"]
        FS["<b>ReadOnlyFileSystem / WritableFileSystem</b><br/><i>(filesystem-java: Local / S3 / Memory)</i>"]
        Utils["<b>gocfl-utils</b><br/><i>(ConcurrentWriter & Multi-Hash Checksums)</i>"]
    end

    App -->|High-Level Simplicity| RepoFacade
    App -.->|Direct Low-Level Control| SR
    RepoFacade --> SR
    RepoFacade --> OBJ
    SR --> FS
    VW --> Utils

    classDef facade fill:#2b4c7e,stroke:#4a90e2,stroke-width:2px,color:#ffffff;
    classDef primitive fill:#495057,stroke:#6c757d,stroke-width:2px,color:#ffffff;
    classDef infra fill:#2d6a4f,stroke:#52b788,stroke-width:2px,color:#ffffff;

    class RepoFacade,Updater,Details facade;
    class SR,OBJ,VW,EXT primitive;
    class FS,Utils infra;
```

### An Optional, Additive Abstraction
Using `OcflRepository` is **entirely optional**:
- **Use `OcflRepository`** if you want clean, one-line methods for folder ingests (`putObject`), granular updates (`updateObject`), safe stream reads (`readFile`, `readString`), lazy ID streaming (`streamObjectIds`), or automated repository validation (`validateRepository`).
- **Use the low-level primitives** (`StorageRoot`, `OcflObject`, `VersionWriter`) if you need custom extension interception, fine-grained control over intermediate streams, or specialized batch migrations.

---

## Architectural Comparison: `gocfl-java` vs. `ocfl-java` Repository

While `OcflRepository` mirrors the programming model of `OCFL/ocfl-java`, its internal execution engine is built upon the modern, lightweight architecture of `gocfl-java`:

| Aspect | `OCFL/ocfl-java` Repository | `gocfl-java` `OcflRepository` |
|---|---|---|
| **Primary Interface** | `io.ocfl.api.OcflRepository` | `org.objectspace.gocfl.ocfl.repository.OcflRepository` |
| **Java Baseline** | Java 11+ | **Java 21+** (leveraging Virtual Threads & Sequenced Collections) |
| **Ingest Pipeline** | Staged in `workDir`, followed by `ATOMIC_MOVE` | **Direct-Write Streaming** via `VersionWriter` (no scratch disk required) |
| **Updater Callback** | `Consumer<OcflObjectUpdater>` | `@FunctionalInterface ObjectUpdaterAction` (throws `IOException` directly) |
| **Object Lookups** | `describeObject` throws `NotFoundException` | `findObject` returns `Optional<ObjectDetails>`, `describeObject` throws specific domain exception |
| **Validation Concurrency** | Sequential iteration | **Java 21 Virtual Threads** (`newVirtualThreadPerTaskExecutor`) |
| **Collection Ergonomics** | Classical indexing (`List.get(...)`) | **Sequenced Collections** (`latestVersion()`, `initialVersion()`) |
| **Resource Safety** | Caller manages `InputStream` | Functional `readFile` with automatic try-with-resources closure |

---

## Core Components & Class Diagram

```mermaid
classDiagram
    class OcflRepository {
        <<interface>>
        +containsObject(objectId) boolean
        +findObject(objectId) Optional~ObjectDetails~
        +describeObject(objectId) ObjectDetails
        +putObject(objectId, sourceDir, versionInfo) void
        +putObject(objectId, sourceFS, versionInfo) void
        +updateObject(objectId, versionInfo, updaterAction) void
        +extractObject(objectId, targetDir) void
        +extractObject(objectId, version, targetDir) void
        +openFile(objectId, logicalPath) InputStream
        +openFile(objectId, version, logicalPath) InputStream
        +readFile(objectId, logicalPath, reader) T
        +readString(objectId, logicalPath) String
        +readBytes(objectId, logicalPath) byte[]
        +streamObjectIds() Stream~String~
        +listObjectIds() List~String~
        +validateObject(objectId) ValidationStatus
        +validateRepository() ValidationStatus
        +purgeObject(objectId) void
        +builder()$ Builder
        +of(storageRoot)$ OcflRepository
        +of(storageRootPath)$ OcflRepository
    }

    class DefaultOcflRepository {
        -StorageRoot storageRoot
        -DigestAlgorithm defaultDigestAlgorithm
        -OcflVersion defaultOcflVersion
        -OcflLogger logger
    }

    class ObjectUpdater {
        <<interface>>
        +addPath(sourcePath, logicalPath) ObjectUpdater
        +addData(data, logicalPath) ObjectUpdater
        +addData(inputStream, logicalPath) ObjectUpdater
        +addFolder(sourceDir) ObjectUpdater
        +addFolder(sourceFS) ObjectUpdater
        +removeFile(logicalPath) ObjectUpdater
        +delete(logicalPath) ObjectUpdater
        +clear() ObjectUpdater
    }

    class ObjectUpdaterAction {
        <<FunctionalInterface>>
        +update(ObjectUpdater updater) void
    }

    class VersionInfo {
        <<record>>
        +String message
        +String userName
        +String userAddress
        +of(message)$ VersionInfo
        +of(message, user, address)$ VersionInfo
    }

    class ObjectDetails {
        <<record>>
        +String id
        +OcflVersion ocflVersion
        +VersionNumber headVersion
        +DigestAlgorithm digestAlgorithm
        +List~VersionDetail~ versions
        +Map files
        +findDigest(logicalPath) Optional~String~
        +findVersion(versionNumber) Optional~VersionDetail~
        +latestVersion() Optional~VersionDetail~
        +initialVersion() Optional~VersionDetail~
    }

    class VersionDetail {
        <<record>>
        +VersionNumber versionNumber
        +Instant created
        +String message
        +String userName
        +String userAddress
        +Map files
    }

    OcflRepository <|.. DefaultOcflRepository
    OcflRepository ..> ObjectUpdaterAction : uses
    ObjectUpdaterAction ..> ObjectUpdater : passes
    OcflRepository ..> ObjectDetails : returns
    OcflRepository ..> VersionInfo : receives
    ObjectDetails *-- VersionDetail : contains
```

---

## Sequence Diagram: Object Ingest & Update Workflow

```mermaid
sequenceDiagram
    autonumber
    actor App as Client Application
    participant Repo as OcflRepository
    participant SR as StorageRoot
    participant Obj as OcflObject
    participant VW as VersionWriter
    participant Upd as ObjectUpdater

    App->>Repo: updateObject(id, versionInfo, updaterAction)
    Repo->>SR: objectExists(id)?
    alt Object exists
        Repo->>SR: loadObject(id)
        SR-->>Repo: OcflObject
    else Object does not exist
        Repo->>SR: createObject(id, version, digestAlgo)
        SR-->>Repo: OcflObject
    end
    Repo->>Obj: startUpdate(message, user, address)
    Obj-->>Repo: VersionWriter
    Repo->>Upd: new DefaultObjectUpdater(writer)
    Repo->>App: updaterAction.update(updater)
    App->>Upd: updater.addData("...", "notes.txt")
    Upd->>VW: addData(bytes, "notes.txt", ...)
    App->>Upd: updater.removeFile("obsolete.txt")
    Upd->>VW: delete("obsolete.txt")
    App-->>Repo: return from lambda
    Repo->>VW: close() (commits version, writes inventory & sidecar)
    Repo->>Obj: close()
    Repo-->>App: update committed successfully
```

---

## Usage Guide & Code Examples

### 1. Creating and Initializing an `OcflRepository`

You can construct an `OcflRepository` using the fluent builder, static factory methods, or convenience shortcuts on the central `Ocfl` class:

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.nio.file.Path;

// Option A: Open an existing repository from local disk
OcflRepository repo = OcflRepository.of(Path.of("/data/archive"));

// Option B: Initialize a new repository with custom configuration via Builder
OcflRepository customRepo = OcflRepository.builder()
        .withPath(Path.of("/data/archive"))
        .withDefaultVersion(OcflVersion.V1_1)
        .withDefaultDigestAlgorithm(DigestAlgorithm.SHA512)
        .build();

// Option C: Using the Ocfl facade
OcflRepository facadeRepo = Ocfl.repository(Path.of("/data/archive"));
```

---

### 2. Configuring Initial Extensions (Storage Root & Object Extensions)

Just as in `gocfl-cli` (where default extensions are specified via `storagerootextensions` in `[init]` and `objectextensions` in `[add]`), initial extension configurations can be provided programmatically when creating storage roots and initializing objects:

#### A. Initializing Storage-Root Extensions (`storagerootextensions`)

When creating a new OCFL storage root, pass the template configuration directory via `ReadOnlyFileSystem`:

```java
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.nio.file.Path;
import java.util.Map;

// 1. Point to your storage root extensions template folder
ReadOnlyFileSystem storageRootExtFS = FileSystemUtils.openLocalReadOnly(Path.of("/path/to/storagerootextensions"));

// 2. Initialize the storage root with layout and root extensions
StorageRoot storageRoot = Ocfl.initStorageRoot(
        Path.of("/data/archive"),
        OcflVersion.V1_1,
        DigestAlgorithm.SHA512,
        Map.of(),              // Optional parameter overrides
        storageRootExtFS,      // Extension config directory
        OcflLogger.nop()
);

// 3. Wrap into an OcflRepository
OcflRepository repo = OcflRepository.builder()
        .withStorageRoot(storageRoot)
        .build();
```

#### B. Pre-Configuring Object Extensions (`objectextensions`)

For objects with specialized extensions (e.g. `0011-direct-clean-path-layout`, `NNNN-indexer`), initialize the object before the first commit or update:

```java
String objectId = "urn:item:001";

// 1. Obtain the write filesystem for the object folder within the storage root
String relFolder = repo.getStorageRoot().idToFolder(objectId);
WritableFileSystem objWriteFS = FileSystemUtils.subWrite(repo.getStorageRoot().getWriteFS(), relFolder);

// 2. Point to the object extensions template folder
ReadOnlyFileSystem objExtFS = FileSystemUtils.openLocalReadOnly(Path.of("/path/to/objectextensions"));

// 3. Initialize object extensions
Ocfl.initObject(
        objWriteFS,
        OcflVersion.V1_1,
        objectId,
        DigestAlgorithm.SHA512,
        Map.of(),
        objExtFS,
        OcflLogger.nop()
);

// 4. Ingest files normally - OcflRepository automatically preserves and executes the configured extensions
repo.putObject(objectId, Path.of("/data/ingest-files"), VersionInfo.of("Initial commit"));
```

---

### 3. Ingesting an Entire Directory (`putObject`)

Import an entire directory tree as a new object or new version:

```java
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;
import java.nio.file.Path;

OcflRepository repo = OcflRepository.of(Path.of("/data/archive"));

// Ingest local folder as v1
repo.putObject("ark:/12345/d1234", Path.of("/data/uploads/deposit-01"),
        VersionInfo.of("Initial deposit of dataset", "Jane Doe", "jane@example.org"));
```

---

### 4. Granular Updates with Throwing Lambdas (`updateObject`)

Using `ObjectUpdaterAction`, mutations can be chained naturally inside a lambda without checked-exception boilerplate:

```java
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;
import java.nio.file.Path;

repo.updateObject("ark:/12345/d1234", VersionInfo.of("Add metadata and remove draft"), updater -> {
    // Add raw string or bytes
    updater.addData("{\"status\": \"published\"}", "metadata/catalog.json");

    // Add file or whole directory from disk
    updater.addPath(Path.of("/data/files/report.pdf"), "documents/final-report.pdf");

    // Remove an existing file from the logical object state
    updater.removeFile("documents/draft.docx");
});
```

---

### 5. Reading Content Safely

`OcflRepository` offers ergonomic reading methods with built-in resource protection:

```java
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import java.io.InputStream;

// 1. Read entire file as UTF-8 String directly
String catalog = repo.readString("ark:/12345/d1234", "metadata/catalog.json");

// 2. Read specific historical version (e.g. v1) as byte array
byte[] oldData = repo.readBytes("ark:/12345/d1234", VersionNumber.of(1), "documents/draft.docx");

// 3. Functional read with automatic stream lifecycle management
Long fileSize = repo.readFile("ark:/12345/d1234", "documents/final-report.pdf", in -> {
    return in.transferTo(OutputStream.nullOutputStream());
});

// 4. Raw InputStream (remember try-with-resources)
try (InputStream in = repo.openFile("ark:/12345/d1234", "documents/final-report.pdf")) {
    processStream(in);
}
```

---

### 6. Inspecting Objects with Java 21 Records & Sequenced Collections

`findObject` returns an `Optional<ObjectDetails>`, avoiding exception-driven control flow:

```java
import org.objectspace.gocfl.ocfl.repository.ObjectDetails;
import org.objectspace.gocfl.ocfl.repository.VersionDetail;
import java.util.Optional;

Optional<ObjectDetails> opt = repo.findObject("ark:/12345/d1234");

if (opt.isPresent()) {
    ObjectDetails details = opt.get();
    System.out.println("Object ID: " + details.id());
    System.out.println("Current HEAD: " + details.headVersion());

    // Java 21 Sequenced Collection ergonomics
    details.latestVersion().ifPresent(v ->
            System.out.println("Latest commit by: " + v.userName() + " at " + v.created()));

    details.initialVersion().ifPresent(v ->
            System.out.println("Created at: " + v.created()));

    // Query digest
    details.findDigest("metadata/catalog.json").ifPresent(digest ->
            System.out.println("Catalog SHA-512: " + digest));
}
```

---

### 7. Lazy ID Streaming for Large Repositories (`streamObjectIds`)

Repositories with 100,000+ objects avoid high memory consumption by streaming IDs lazily:

```java
try (var idStream = repo.streamObjectIds()) {
    idStream.filter(id -> id.startsWith("ark:/12345/"))
            .limit(10)
            .forEach(System.out::println);
}
```

---

### 8. Fast Parallel Validation via Java 21 Virtual Threads

`validateRepository()` discovers all object directories and verifies their compliance concurrently using Java 21 lightweight virtual threads:

```java
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

// Validates entire repository concurrently across all objects
ValidationStatus repoStatus = repo.validateRepository();

if (repoStatus.isValid()) {
    System.out.println("Repository is healthy and specification compliant.");
} else {
    repoStatus.getErrors().forEach(e -> System.err.println(e.getCode() + ": " + e.getMessage()));
}
```

---

### 9. Domain-Specific Exception Handling

Instead of catching generic `FileNotFoundException`, callers can catch specific typed exceptions:

```java
import org.objectspace.gocfl.ocfl.repository.OcflObjectNotFoundException;
import org.objectspace.gocfl.ocfl.repository.OcflFileNotFoundException;

try {
    String text = repo.readString("non-existent-id", "file.txt");
} catch (OcflObjectNotFoundException e) {
    System.err.println("Object missing: " + e.getObjectId());
} catch (OcflFileNotFoundException e) {
    System.err.println("File missing in object " + e.getObjectId() + ": " + e.getLogicalPath());
}
```

---

### 10. Transparent Version Upgrades ("Upgrade on Write")

When managing long-lived digital archives containing older OCFL 1.0 objects, `OcflRepository` can automatically and transparently upgrade objects to OCFL 1.1 whenever a new version (`v2`, `v3`, ...) is committed, avoiding risky mass-migration batch jobs:

```mermaid
sequenceDiagram
    autonumber
    actor Caller as Service / Application Task
    participant Repo as OcflRepository
    participant Lock as ObjectLock
    participant Obj as OcflObject
    participant Writer as VersionWriter
    participant Storage as Storage (WritableFileSystem)

    Caller->>Repo: updateObject("ark:/12345/d1", info, updater -> ...)
    Repo->>Lock: doInWriteLock("ark:/12345/d1")
    Repo->>Storage: Read existing object
    Storage-->>Repo: Object loaded (detected as OCFL 1.0)

    alt upgradeObjectsOnWrite == true && obj.version < repo.defaultVersion (1.1)
        Repo->>Obj: withTargetVersion(OcflVersion.V1_1)
    end

    Repo->>Obj: startUpdate(...)
    Obj-->>Writer: VersionWriter initialized
    Repo->>Caller: updaterAction.update(updater)
    Caller->>Writer: addData(...) / removeFile(...)
    Caller-->>Repo: Update actions finished

    Writer->>Writer: close() / commit()
    opt Upgrade Active
        Writer->>Storage: Delete '0=ocfl_object_1.0'
        Writer->>Storage: Write '0=ocfl_object_1.1'
        Writer->>Writer: Update inventory 'type' to 1.1 spec URL
    end
    Writer->>Storage: Write 'v2/inventory.json' (1.1) & Sidecar
    Writer->>Storage: Write 'inventory.json' (1.1) & Sidecar
    Writer-->>Repo: Version finalized
    Repo-->>Caller: Commit complete (Object is now valid OCFL 1.1)
```

#### Configuring Upgrade on Write
Enable the option on the `OcflRepository.builder()`:

```java
OcflRepository repo = OcflRepository.builder()
        .withPath(Path.of("/data/archive"))
        .withDefaultVersion(OcflVersion.V1_1)
        .withUpgradeObjectsOnWrite(true) // Automatically upgrade older OCFL 1.0 objects when written
        .build();
```

- **Historical Integrity**: Previous version directories (e.g. `v1/inventory.json`) remain strictly untouched as OCFL 1.0.
- **Specification Conformance**: The object root Namaste declaration is atomically updated to `0=ocfl_object_1.1` and passes all standard OCFL 1.1 validation checks.

---

## Distributed Locking & Clustering (`org.objectspace.gocfl.ocfl.lock`)

To safely coordinate concurrent mutations across multiple threads or clustered application nodes, `gocfl-core` includes a first-class, modern Java locking framework.

> 📖 **Full Documentation**: For in-depth architectural details, database schemas, Redis adapters, and standalone usage examples, see [**docs/lock.md**](lock.md).

```mermaid
flowchart TD
    subgraph LockAPI ["ObjectLock Interface (`org.objectspace.gocfl.ocfl.lock`)"]
        OL["<b>ObjectLock</b><br/>• <code>doInWriteLock(id, action)</code><br/>• <code>lockWrite(id, timeout)</code>"]
    end

    subgraph LockImpls ["Locking Implementations"]
        Mem["<b>InMemoryObjectLock</b><br/><i>(JVM-Local, Reentrant, Virtual Thread Friendly)</i>"]
        DB["<b>DbObjectLock</b><br/><i>(SQL Lease Locking: Postgres, MariaDB, MySQL, H2, SQLite)</i>"]
        Redis["<b>RedisObjectLock</b><br/><i>(Redis SET NX PX + Lua Scripts + RESP Socket)</i>"]
        NoOp["<b>NoOpObjectLock</b><br/><i>(Unsynchronized / Single-Threaded)</i>"]
    end

    subgraph RepoLayer ["Repository Integration"]
        Repo["<b>OcflRepository / DefaultOcflRepository</b><br/><i>(putObject, updateObject, purgeObject)</i>"]
    end

    OL --> Mem
    OL --> DB
    OL --> Redis
    OL --> NoOp
    Repo -->|Coordinating Writes| OL

    classDef api fill:#2b4c7e,stroke:#4a90e2,stroke-width:2px,color:#ffffff;
    classDef impl fill:#2d6a4f,stroke:#52b788,stroke-width:2px,color:#ffffff;
    classDef repo fill:#495057,stroke:#6c757d,stroke-width:2px,color:#ffffff;

    class OL api;
    class Mem,DB,Redis,NoOp impl;
    class Repo repo;
```

### 1. In-Memory Locking (JVM-Local Concurrency)

`InMemoryObjectLock` uses per-object `ReentrantLock` instances with automatic reference-counted cleanup:

```java
import org.objectspace.gocfl.ocfl.lock.ObjectLock;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;

OcflRepository repo = OcflRepository.builder()
        .withPath(Path.of("/data/archive"))
        .withObjectLock(ObjectLock.inMemory())
        .build();
```

### 2. Distributed Database Locking (`DbObjectLock`)

`DbObjectLock` manages cluster-wide write leases in a standard SQL database table (`ocfl_object_lock`), supporting PostgreSQL, MariaDB/MySQL, H2, SQLite, and Oracle:

```java
import org.objectspace.gocfl.ocfl.lock.DbObjectLock;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import javax.sql.DataSource;
import java.time.Duration;

DbObjectLock dbLock = DbObjectLock.builder()
        .dataSource(dataSource)
        .tableName("ocfl_object_lock")
        .leaseDuration(Duration.ofSeconds(60))
        .waitTimeout(Duration.ofSeconds(15))
        .autoCreateTable(true)
        .enableHeartbeat(true)
        .build();

OcflRepository clusteredRepo = OcflRepository.builder()
        .withPath(Path.of("/data/shared-archive"))
        .withObjectLock(dbLock)
        .build();
```

### 3. Distributed Redis Locking (`RedisObjectLock`)

`RedisObjectLock` provides sub-millisecond distributed locking via Redis atomic `SET NX PX` and atomic Lua release scripts:

```java
import org.objectspace.gocfl.ocfl.lock.RedisObjectLock;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;

// Option A: Out-of-the-box zero-dependency RESP socket client
RedisObjectLock redisLock = RedisObjectLock.builder()
        .host("redis.internal.net")
        .port(6379)
        .password("secret")
        .keyPrefix("ocfl:locks:")
        .leaseDuration(Duration.ofSeconds(30))
        .build();

// Option B: Modular adapter with any external client (Jedis, Lettuce, Redisson, Quarkus)
RedisObjectLock customRedisLock = RedisObjectLock.builder()
        .clientAdapter((cmd, args) -> jedis.sendCommand(Protocol.Command.valueOf(cmd), toStringArray(args)))
        .build();

OcflRepository redisRepo = OcflRepository.builder()
        .withPath(Path.of("/data/shared-archive"))
        .withObjectLock(redisLock)
        .build();
```

---

## Caching & Cloud Consistency (`org.objectspace.gocfl.ocfl.cache` & `org.objectspace.gocfl.ocfl.metadata`)

To optimize S3/cloud roundtrips and provide $O(1)$ lookups, `OcflRepository` seamlessly coordinates with `InventoryCache` and `ObjectMetadataStore`.

> ⚠️ **Archival Architecture Notice & Recommendation**:
> In digital preservation workflows and production archival environments, relying on a standalone inventory cache is **not recommended**.
> Instead, operational and discovery tasks (such as object lookups, metadata tracking, state management, existence checks, and catalog search) should be integrated with and handled by the surrounding **Archival Information System (Archivsystem)** or preservation metadata repository.
> 
> 📖 **Full Architectural Guidance**: See [**docs/cache.md**](cache.md) for detailed explanations on archive system integration vs. caching, database schemas, Redis caching, and low-level SPI pass-through.

```mermaid
flowchart TD
    subgraph RepoLayer ["OcflRepository Facade"]
        Repo["<b>DefaultOcflRepository</b>"]
    end

    subgraph Caching ["Caching Subsystem"]
        IC["<b>InventoryCache</b><br/>• <code>InMemoryInventoryCache</code> (LRU/TTL)<br/>• <code>RedisInventoryCache</code> (Clustered)"]
    end

    subgraph Metadata ["Consistency & Indexing Layer"]
        MS["<b>ObjectMetadataStore</b><br/>• <code>DbObjectMetadataStore</code> (SQL Tables)<br/>• <code>InMemoryObjectMetadataStore</code>"]
    end

    subgraph Storage ["Storage Root (S3 / FileSystem)"]
        S3["<b>StorageRoot / S3 Bucket</b>"]
    end

    Repo -->|"1. Fast Cached Reads"| IC
    Repo -->|"2. O(1) Index & Streaming"| MS
    Repo -->|"3. Storage Fallback / Writes"| S3
```

### Full Enterprise Repository Example (Locking + Caching + Metadata Index)

```java
import org.objectspace.gocfl.ocfl.cache.InventoryCache;
import org.objectspace.gocfl.ocfl.lock.DbObjectLock;
import org.objectspace.gocfl.ocfl.metadata.DbObjectMetadataStore;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import javax.sql.DataSource;
import java.nio.file.Path;
import java.time.Duration;

DataSource dataSource = getProductionDataSource();

OcflRepository enterpriseRepo = OcflRepository.builder()
        .withPath(Path.of("/data/archive-storage-root"))
        // 1. Distributed Write Lock
        .withObjectLock(DbObjectLock.of(dataSource))
        // 2. High-Performance LRU/TTL Inventory Cache
        .withInventoryCache(InventoryCache.inMemory(20_000, Duration.ofMinutes(30)))
        // 3. Database Metadata Consistency & Fast Index Store
        .withMetadataStore(DbObjectMetadataStore.of(dataSource))
        // 4. Transparent Upgrades on Write (1.0 -> 1.1)
        .withUpgradeObjectsOnWrite(true)
        .build();
```
