# Comparative Analysis: `gocfl-core` vs. `OCFL/ocfl-java`

This document provides a technical comparison between the **`gocfl-core`** module (part of the [`gocfl-java`](https://github.com/ocfl-archive/gocfl) suite by University Library Basel) and the official reference implementation **[`OCFL/ocfl-java`](https://github.com/OCFL/ocfl-java)** (maintained under the OCFL GitHub organization).

Both libraries implement the [Oxford Common File Layout (OCFL)](https://ocfl.io) specification in Java, but they stem from different architectural philosophies, target different runtime baselines, and optimize for distinct application scenarios.

---

## 1. Executive Summary

| Feature / Dimension | `gocfl-core` (`gocfl-java`) | `OCFL/ocfl-java` |
|---|---|---|
| **Origin & Heritage** | Java 21+ port of the Go [`gocfl`](https://github.com/ocfl-archive/gocfl) reference tool. | Official Java OCFL implementation by OCFL community (UW–Madison). |
| **Primary Architectural Pattern** | Specification Primitives & Domain Engine (`OcflObject`, `StorageRoot`), complemented by an **optional High-Level Repository Facade** (`org.objectspace.gocfl.ocfl.repository.OcflRepository`) modeled after `ocfl-java`. | High-Level Repository Pattern (`OcflRepository`, `MutableOcflRepository`). |
| **Java Baseline** | **Java 21+** (compatible with Java 25). | **Java 11+** (LTS baseline). |
| **Modern Concurrency** | Java 21 Virtual Threads, non-blocking circular pipes (`gocfl-utils`). | `CompletableFuture`, classical thread pools (`ExecutorService`). |
| **Storage Backends** | Generic NIO.2 `FileSystem` / `ExtensionFileSystem`, local disk, Jimfs, Amazon S3 (`software.amazon.nio.s3:aws-java-nio-spi-for-s3`). | Local FileSystem, native Amazon S3 (`ocfl-java-aws` via AWS SDK v2 & CRT). |
| **Ingest / Write Strategy** | **Direct-Write Streaming**: Multi-hash computation in a single pass without mandatory scratch staging. | **Staging in Work Directory**: Version assembled in `workDir` and moved atomically (`ATOMIC_MOVE`). |
| **Distributed Locking** | **Built-in Modern Locking** (`org.objectspace.gocfl.ocfl.lock`): Virtual Thread `InMemoryObjectLock`, SQL Lease `DbObjectLock` (Postgres, MariaDB/MySQL, H2, SQLite, Oracle), and `RedisObjectLock`. | Built-in Database Locks (`DbObjectLock` for PostgreSQL, MariaDB, H2). |
| **Caching & Metadata Layer** | **Pluggable Caching & Metadata Store** (`org.objectspace.gocfl.ocfl.cache`, `org.objectspace.gocfl.ocfl.metadata`): Virtual-Thread-safe LRU/TTL `InMemoryInventoryCache`, cluster-wide `RedisInventoryCache`, and DB-backed metadata store `DbObjectMetadataStore` (SQL); with OAIS guidance for Archivsystem integration. | In-memory Caffeine cache (`inventoryCache`) + Cloud DB metadata cache (`ObjectDetailsDatabase`). |
| **Extension Framework** | **Decoupled 11-Hook SPI** (`ExtensionStorageRootPath`, `ExtensionFixityDigest`, `ExtensionStream`, etc.). | Minimal marker interface (`OcflExtension`), primarily focused on storage layouts. |
| **Supported OCFL Specs** | OCFL **1.0**, **1.1** (with transparent upgrade on write), and draft stubs for **2.0**. | OCFL **1.0** and **1.1** (with upgrade on write). |
| **Mutable HEAD (Ext 0005)**| Not implemented (strictly immutable version commits). | **Fully supported** (`MutableOcflRepository`). |
| **Validation Architecture** | Dynamic JSON catalogs (`validation_errors_1.x.json`), codes `E000`–`E112` / `W000`–`W016`, version remapping. | Built-in programmatic validator (`Validator`, `ValidationCode`). |
| **CLI & Ecosystem** | Includes comprehensive Picocli CLI (`gocfl-cli`), matching Go `gocfl`. | Pure library (no official CLI included in repository). |

---

## 2. High-Level Architecture Comparison

### 2.1. `gocfl-core` Modular Architecture
`gocfl-core` is structured around domain entities representing the OCFL specification itself (`OcflObject`, `StorageRoot`, `Inventory`, `Version`), complemented by an optional high-level repository facade (`org.objectspace.gocfl.ocfl.repository`) and supported by companion modules for high-throughput streaming and layout extensions.

```mermaid
graph TB
    subgraph GocflSuite ["gocfl-java Ecosystem"]
        CLI["gocfl-cli<br/><i>(Terminal CLI tool)</i>"]
        Examples["gocfl-examples<br/><i>(Lifecycle & API Examples)</i>"]
        
        subgraph GocflCore ["gocfl-core (Core Engine)"]
            Repo["Repository Facade (Optional)<br/><code>org.objectspace.gocfl.ocfl.repository</code>"]
            Lock["Distributed Locking<br/><code>org.objectspace.gocfl.ocfl.lock</code>"]
            Cache["Caching & Metadata<br/><code>org.objectspace.gocfl.ocfl.cache</code> & <code>metadata</code>"]
            Facade["Ocfl Facade<br/><code>org.objectspace.gocfl.ocfl.Ocfl</code>"]
            Factory["Unified Factories<br/><code>FactoryObject</code> / <code>FactoryStorageRoot</code>"]
            Domain["Domain Models<br/><code>OcflObject</code> & <code>StorageRoot</code>"]
            Inv["Inventory & Validation<br/><code>Inventory</code>, <code>ValidationStatus</code>"]
            SPI["Extension Hook SPI<br/><code>11 Lifecycle Hooks</code>"]
        end
        
        subgraph GocflUtils ["gocfl-utils"]
            CW["ConcurrentWriter<br/><i>(Virtual Threads & Circular Pipes)</i>"]
            CS["ChecksumOutputStream<br/><i>(Multi-Hash Single-Pass)</i>"]
        end
        
        subgraph GocflExt ["gocfl-extensions"]
            Layouts["Storage Layouts<br/><i>(0002, 0003, 0004, 0006, 0007, 0010, 0011, 0012)</i>"]
            Digests["Fixity Algorithms<br/><i>(0001, 0009)</i>"]
        end
    end

    CLI --> GocflCore
    Examples --> GocflCore
    GocflCore --> GocflUtils
    GocflExt --> SPI
    GocflExt --> GocflUtils
    Repo --> Domain
    Repo --> Lock
    Repo --> Cache
    Facade --> Repo
    Facade --> Factory
    Factory --> Domain
    Domain --> Inv
    Domain --> SPI
```

### 2.2. `OCFL/ocfl-java` Repository Architecture
`ocfl-java` uses an opinionated repository pattern, grouping operations behind a unified `OcflRepository` interface designed for long-running service backends.

```mermaid
graph TB
    subgraph OcflJavaRepo ["OCFL/ocfl-java Ecosystem"]
        ClientApp["Client Application / Repository Service"]
        
        subgraph OcflApi ["ocfl-java-api"]
            RepoAPI["OcflRepository / MutableOcflRepository"]
            Models["Domain Models<br/><code>ObjectVersionId</code>, <code>VersionInfo</code>"]
            Updater["OcflObjectUpdater"]
        end
        
        subgraph OcflCoreMod ["ocfl-java-core"]
            DefaultRepo["DefaultOcflRepository"]
            StorageSPI["OcflStorage / Storage Layer"]
            WorkDir["WorkDir Staging Coordinator"]
            Locking["ObjectLock<br/><i>(In-Memory / DbObjectLock)</i>"]
            Cache["Inventory Cache<br/><i>(Caffeine / ObjectDetailsDb)</i>"]
            Validator["Inventory & Object Validator"]
        end
        
        subgraph OcflAwsMod ["ocfl-java-aws"]
            S3Client["OcflS3Client<br/><i>(AWS SDK v2 + CRT + TransferManager)</i>"]
        end
        
        FSStorage["FileSystemStorage"]
    end

    ClientApp --> RepoAPI
    RepoAPI --> DefaultRepo
    DefaultRepo --> StorageSPI
    DefaultRepo --> WorkDir
    DefaultRepo --> Locking
    DefaultRepo --> Cache
    StorageSPI --> FSStorage
    StorageSPI --> S3Client
```

---

## 3. Storage Layer & Ingest Pipeline

The ingest pipeline is one of the most fundamental technical divergences between the two libraries.

### 3.1. Ingest Strategy Comparison

```mermaid
sequenceDiagram
    autonumber
    box rgb(240, 248, 255) gocfl-core: Direct-Write Streaming Pipeline
    participant App1 as Application
    participant VW as VersionWriter
    participant CS as ChecksumOutputStream (gocfl-utils)
    participant EFS as ExtensionFileSystem (Target Path)
    end

    App1->>VW: addData(stream, "data/file.bin")
    VW->>CS: new ChecksumOutputStream([SHA512, MD5, BLAKE2b], targetOut)
    CS->>EFS: Stream bytes directly to "v1/content/data/file.bin"
    CS-->>VW: Calculated digests {SHA512, MD5, BLAKE2b}
    VW->>VW: Update manifest & fixity blocks
    App1->>VW: close()
    VW->>EFS: Commit v1/inventory.json & sidecar (and root inventory.json)
```

```mermaid
sequenceDiagram
    autonumber
    box rgb(255, 245, 238) ocfl-java: Staging & Atomic Move Pipeline
    participant App2 as Application
    participant Repo as OcflRepository
    participant Lock as DbObjectLock
    participant Work as WorkDir (Staging Directory)
    participant Storage as OcflStorage (Storage Root)
    end

    App2->>Repo: updateObject(id, versionInfo, updater)
    Repo->>Lock: acquireLock(id)
    Repo->>Work: Create staging folder for version
    App2->>Work: updater.addPath(...) / updater.writeFile(...)
    Repo->>Work: Verify staged version digests (verifyStaging)
    Repo->>Work: Generate staged inventory.json & sidecar
    Repo->>Storage: Atomic move / copy staged folder into object root (Files.move)
    Repo->>Storage: Write root inventory.json & sidecar
    Repo->>Work: Cleanup work directory
    Repo->>Lock: releaseLock(id)
```

### Key Differences in Ingest & Storage:
1. **Work Directory Dependency**:
   - `ocfl-java` strictly requires a `workDir`. On local filesystems, this `workDir` **must** reside on the exact same physical mount/partition as the OCFL storage root to enable `AtomicMoveNotSupportedException`-safe atomic renames (`Files.move(..., StandardCopyOption.ATOMIC_MOVE)`).
   - `gocfl-core` does not require a scratch/work directory. Files are streamed directly into the destination object version directory via `ExtensionFileSystem`, computing cryptographic digests on the fly.
2. **Cloud Storage (Amazon S3)**:
   - `ocfl-java` provides production-grade, out-of-the-box Amazon S3 support via `ocfl-java-aws`. It integrates the AWS CRT (Common Runtime) HTTP client and S3 Transfer Manager for multipart uploads.
   - `gocfl-core` leverages the standard Java NIO.2 `FileSystem` abstraction and natively integrates with the AWS S3 NIO.2 SPI (`software.amazon.nio.s3:aws-java-nio-spi-for-s3`). This enables direct, streaming read and write operations on `s3://` URIs across both the Java API and the `gocfl-cli` tool without mandatory staging directories or proprietary client wrappers.
3. **Stream Multiplexing & Virtual Threads**:
   - `gocfl-core` integrates `gocfl-utils`, featuring `ConcurrentWriter` built on **Java 21 Virtual Threads** and non-blocking circular buffer pipes. An incoming data stream can be broadcast concurrently to multiple digest engines and storage targets with near-zero memory footprint and no thread pool saturation.

---

## 4. Extension Architecture & SPI

OCFL relies heavily on extensions for storage layouts, fixity algorithms, path sanitization, and lifecycle hooks.

### 4.1. Extension Mechanism Comparison

```mermaid
classDiagram
    class GocflExtensionFramework {
        <<gocfl-core SPI>>
        +ExtensionArea
        +ExtensionContentChange
        +ExtensionFixityDigest
        +ExtensionMetadata
        +ExtensionNewVersion
        +ExtensionObjectChange
        +ExtensionObjectContentPath
        +ExtensionObjectExtractPath
        +ExtensionObjectStatePath
        +ExtensionStorageRootPath
        +ExtensionStream
    }

    class GocflManager {
        +GocflExtensionManager
        +InitialExtension (initial)
        +Autoconfigurable
        +DefaultExtensionFactory
    }

    class OcflJavaExtensionFramework {
        <<ocfl-java SPI>>
        +OcflExtension (Marker)
        +OcflStorageLayoutExtension
    }

    GocflManager --> GocflExtensionFramework : manages & invokes
    OcflJavaExtensionFramework <|-- OcflStorageLayoutExtension : only layout supported
```

### 4.2. Extension Hook Coverage

| Extension Hook / Capability | `gocfl-core` | `OCFL/ocfl-java` |
|---|---|---|
| **Storage Root Layout Mapping** | `ExtensionStorageRootPath` | `OcflStorageLayoutExtension` |
| **Supported Storage Layouts** | **8 Layouts**: 0002, 0003, 0004, 0006, 0007, 0010, 0011 (clean path), 0012 | **5 Layouts**: 0002, 0003, 0004, 0006, 0007 |
| **Fixity Digest Algorithms** | `ExtensionFixityDigest` (0001, 0009: Blake2b, MD5, SHA-1/256/512, Size) | Hardcoded registry (`DigestAlgorithmRegistry`) |
| **Stream Interception & Transformation** | `ExtensionStream` (on-the-fly encryption, compression, filtering) | Not supported |
| **Content Path Rewriting** | `ExtensionObjectContentPath` | Pre-configured `LogicalPathMapper` |
| **Object State Rewriting** | `ExtensionObjectStatePath` | Not supported |
| **Extraction Path Manipulation** | `ExtensionObjectExtractPath` | Not supported |
| **Object & Version Lifecycle Hooks** | `ExtensionNewVersion`, `ExtensionObjectChange`, `ExtensionContentChange` | Not supported |
| **Virtual Filesystem Wrapping** | `ExtensionFileSystem` (can wrap storage per extension) | Internal `Storage` interface |
| **Mutable HEAD Extension (0005)** | Not implemented | **Fully implemented** via `MutableOcflRepository` |

`gocfl-core` offers an extensible plugin SPI with 11 distinct hook interfaces that allow custom extensions to intercept every stage of the OCFL lifecycle. `ocfl-java` confines its extension SPI to storage layouts, while baking Mutable HEAD (0005) directly into the repository core.

---

## 5. Concurrency, Locking & State Management

| Aspect | `gocfl-core` | `OCFL/ocfl-java` |
|---|---|---|
| **Target Concurrency Model** | Local high-throughput concurrency via Java 21 Virtual Threads & streaming pipes, plus multi-node clustering. | Multi-node clustered deployment with distributed locks and database persistence. |
| **Write Locking** | **Built-in `ObjectLock`**: `InMemoryObjectLock` (Virtual Thread friendly), `DbObjectLock` (SQL lease locking for PostgreSQL, MariaDB/MySQL, H2, SQLite, Oracle), and `RedisObjectLock`. | Built-in `ObjectLock`: in-memory lock or `DbObjectLock` (PostgreSQL, MariaDB, H2). |
| **Inventory Caching** | **Pluggable `InventoryCache` SPI**: Virtual-Thread-safe LRU/TTL `InMemoryInventoryCache` and cluster-wide `RedisInventoryCache`, alongside architectural guidance recommending external Archival System catalog integration for production OAIS workflows. | In-memory **Caffeine** cache (`inventoryCache`) with automatic invalidation. |
| **Cloud Consistency Mitigation** | **`ObjectMetadataStore`**: Relational SQL (`DbObjectMetadataStore` supporting Postgres, MariaDB, SQLite, H2, Oracle) and in-memory metadata store for $O(1)$ object existence checks, fast ID streaming, and S3 consistency. | `ObjectDetailsDatabase`: DB-backed inventory metadata table to overcome cloud S3 eventual consistency. |
| **Mutable Staging (Draft Versions)** | Commits directly to final version; staging must be handled by caller. | Native **Mutable HEAD**: Stage files across multiple sessions, inspect diffs, and commit or rollback atomically. |

---

## 6. OCFL Specification Coverage & Validation

### 6.1. Specification Versions
- **`gocfl-core`**:
  - Implements **OCFL 1.0** and **OCFL 1.1**.
  - Features automated transparent version upgrading: `upgradeObjectsOnWrite(true)` in `OcflRepository` upgrades legacy OCFL 1.0 objects to OCFL 1.1 upon the next version write operation.
  - Includes prepared structural stubs and factories for the upcoming **OCFL 2.0** (`OcflVersion.V2_0`, `OcflObjectV20`, `StorageRootV20`).
- **`OCFL/ocfl-java`**:
  - Implements **OCFL 1.0** and **OCFL 1.1**.
  - Features automated version upgrading: `upgradeObjectsOnWrite(true)` upgrades 1.0 objects to 1.1 upon the next write operation.

### 6.2. Validation Engine Comparison
Both libraries validate OCFL objects against the official validation codes, but their design diverges:

- **`gocfl-core` (`org.objectspace.gocfl.ocfl.validation`)**:
  - Complete catalogue of official error codes (`E000`–`E112`) and warnings (`W000`–`W016`).
  - Dynamic specification catalogs loaded from JSON (`validation_errors_1.0.json`, `validation_errors_1.1.json`), containing official descriptions and documentation hyperlinks (`https://ocfl.io/1.1/spec/validation-codes.html#E...`).
  - Automatic error code remapping between versions (e.g. `E104` introduced in OCFL 1.1 is automatically mapped back to `E001` when validating in OCFL 1.0 mode).
  - Immutable `ValidationError` instances with fluent context builders (`appendContext`, `appendDescription`).
  - Thread-safe `ValidationStatus` collector with deduplication and hierarchical error sorting (`compact()`).
  - Structured logging via SLF4J 2.0+ fluent API with contextual key-value attributes.
- **`OCFL/ocfl-java` (`io.ocfl.core.validation`)**:
  - Programmatic validation checking object layout, Namaste declarations, inventories, sidecars, and file digests.
  - Returns `ValidationResults` containing `ValidationIssue` objects and `ValidationCode` enums.
  - Tightly coupled to the repository validation API (`repo.validateObject(...)`).

---

## 7. Ecosystem & Tooling

```mermaid
graph LR
    subgraph GocflEcosystem ["gocfl-java Ecosystem"]
        G_Core["gocfl-core<br/>(Spec Engine)"]
        G_Utils["gocfl-utils<br/>(Virtual Threads & Checksums)"]
        G_Ext["gocfl-extensions<br/>(8 Layouts, Fixities)"]
        G_CLI["gocfl-cli<br/>(Picocli CLI Tool)"]
        G_Ex["gocfl-examples<br/>(Runnable Guides)"]
    end

    subgraph OcflJavaEcosystem ["OCFL/ocfl-java Ecosystem"]
        O_API["ocfl-java-api<br/>(Public Interfaces)"]
        O_Core["ocfl-java-core<br/>(Repository & Storage)"]
        O_AWS["ocfl-java-aws<br/>(Native Amazon S3)"]
        O_Itest["ocfl-java-itest<br/>(Integration Tests)"]
    end
```

- **`gocfl-cli`**: `gocfl-java` includes a first-class, standalone Command-Line Interface implemented with Picocli (`gocfl-cli`). It mirrors the official Go `gocfl` CLI tool, providing commands for storage root initialization, object validation, fast extraction, metadata inspection, and version creation.
- **`ocfl-java`**: Does not provide a CLI. It is strictly an embedded Java library for integration into third-party servers, microservices, or repository frameworks.

---

## 8. Advantages & Disadvantages (Pros & Cons)

### 8.1. `gocfl-core` (`gocfl-java`)

#### Advantages (Pros)
- **Modern Java 21+ Architecture**: Leverages Virtual Threads, records, pattern matching, sequenced collections, and modern stream APIs for maximum throughput and minimal overhead.
- **Optional High-Level Repository Facade (Inspired by `ocfl-java`)**: Provides `org.objectspace.gocfl.ocfl.repository.OcflRepository` for developers seeking the high-level DX of `ocfl-java` (`putObject`, `updateObject`, `readFile`, `streamObjectIds`, `validateRepository`) while maintaining direct-write streaming and zero scratch-disk requirements.
- **Transparent Specification Upgrades ("Upgrade on Write")**: Seamlessly upgrades legacy OCFL 1.0 objects to OCFL 1.1 on write (`withUpgradeObjectsOnWrite(true)`) while preserving historical versions.
- **Enterprise Distributed Locking (`org.objectspace.gocfl.ocfl.lock`)**: Out-of-the-box support for database-backed lease locking (`DbObjectLock` for PostgreSQL, MariaDB/MySQL, H2, SQLite, Oracle) and Redis distributed locking (`RedisObjectLock`).
- **High-Performance Caching & Cloud Consistency (`org.objectspace.gocfl.ocfl.cache` & `org.objectspace.gocfl.ocfl.metadata`)**: Built-in Virtual-Thread-safe LRU/TTL inventory caching (`InMemoryInventoryCache`), cluster-wide Redis caching (`RedisInventoryCache`), and database-backed metadata stores (`DbObjectMetadataStore`) for $O(1)$ object existence checks and scalable ID streaming.
- **High-Throughput Streaming (`gocfl-utils`)**: `ConcurrentWriter` fans out incoming streams to multiple checksum algorithms and storage targets concurrently via non-blocking circular pipes without intermediate disk buffering.
- **No Mandatory Scratch / Work Directory**: Writes directly to target storage or virtual filesystems, eliminating filesystem boundary limitations and `ATOMIC_MOVE` mount restrictions.
- **Comprehensive Extension SPI**: 11 lifecycle hooks allow fine-grained customization (stream filtering, metadata injection, path transformation, fixity computation).
- **Broad Storage Layout Support**: Supports 8 storage layouts (including direct clean path `0011` and multi-delimiter omission `0012`).
- **Complete Validation & Diagnostic Framework**: Rich JSON-backed error catalog (`E000`–`E112`), specification links, version remapping, and structured SLF4J 2.0+ fluent logging.
- **Prepared for OCFL 2.0**: Out-of-the-box structural preparations for future OCFL 2.0 drafts.
- **Turnkey CLI Included**: `gocfl-cli` allows terminal usage, batch operations, shell scripting, and CI/CD pipelines without writing Java code.
- **Cross-Language Fidelity**: Consistent behavior and design with the reference Go implementation (`gocfl`).

#### Disadvantages (Cons)
- **NIO.2-Based S3 Integration**: Relies on standard Java NIO.2 S3 provider (`software.amazon.nio.s3:aws-java-nio-spi-for-s3`) rather than a proprietary, bespoke AWS CRT client module (like `ocfl-java-aws`).
- **No Mutable HEAD (Extension 0005)**: Does not support staged draft commits; every version written must be immutable.
- **Requires Java 21+**: Cannot be used in legacy runtimes restricted to Java 11 or Java 17.

---

### 8.2. `OCFL/ocfl-java`

#### Advantages (Pros)
- **Enterprise-Ready Repository Abstraction**: Intuitive `OcflRepository` API with convenient methods (`putObject`, `updateObject`, `purgeObject`, `describeObject`).
- **Production-Ready Amazon S3 Support**: `ocfl-java-aws` provides first-class, optimized S3 integration using AWS SDK v2, CRT client, and Transfer Manager.
- **Built-in Distributed Locking (`DbObjectLock`)**: Out-of-the-box distributed object locks for PostgreSQL, MariaDB, and H2, making it safe for multi-node web clusters.
- **Full Mutable HEAD Support (Extension 0005)**: `MutableOcflRepository` allows staging, updating, diffing, and purging in-progress drafts before committing an immutable OCFL version.
- **Performance Caching**: Built-in Caffeine in-memory inventory cache and database metadata cache (`ObjectDetailsDatabase`).
- **Broader Java Compatibility (Java 11+)**: Runs on any modern LTS version from Java 11 upwards.
- **Official OCFL Organization Backing**: Maintained directly under the `github.com/OCFL` organization with widespread adoption in digital library systems.

#### Disadvantages (Cons)
- **Mandatory Same-Mount Work Directory**: Local filesystem operations require a separate `workDir` on the same disk mount to execute atomic directory renames.
- **Limited Extension SPI**: Extension hooks are restricted to storage layout path mapping (`OcflStorageLayoutExtension`); cannot intercept streams, metadata, or version lifecycle events.
- **Smaller Layout Catalog**: Lacks extensions `0010`, `0011`, and `0012`.
- **Fewer Database Lock Dialects**: Supports PostgreSQL, MariaDB, and H2 (lacks SQLite and Oracle support, and has no Redis locking).
- **Heavier Ingest Footprint**: Files are staged in the work directory before being moved, introducing local disk I/O and staging verification passes.
- **No Native CLI**: No command-line interface provided in the repository for administrative scripts or terminal usage.
- **Older Concurrency Primitives**: Relies on classical thread pools and `CompletableFuture` rather than Java 21 Virtual Threads.

---

## 9. Decision Matrix: When to Use Which?

```mermaid
flowchart TD
    Start["New OCFL Java Project"] --> JavaQ{"Requires Java 11 or 17<br/>LTS compatibility?"}
    
    JavaQ -- Yes --> ChoiceOcflJava["<b>Choose OCFL/ocfl-java</b><br/>• Java 11/17 LTS runtime compatibility<br/>• Mutable HEAD (0005) draft staging<br/>• Dedicated ocfl-java-aws CRT client"]
    
    JavaQ -- No --> DraftQ{"Requires Mutable HEAD (0005)<br/>multi-session draft staging?"}
    
    DraftQ -- Yes --> ChoiceOcflJava
    
    DraftQ -- No --> ChoiceGocfl["<b>Choose gocfl-core / gocfl-java</b><br/>• Java 21+ Virtual Threads & streaming pipes<br/>• Zero scratch-disk direct write streaming<br/>• Modern DB & Redis Locking (Postgres/MariaDB/SQLite/H2/Oracle/Redis)<br/>• S3 NIO.2 SPI support (s3://)<br/>• Cache & Metadata Stores + Archival Guidance<br/>• 11 Extension SPI hooks & 8 layouts<br/>• Full Validation Error Catalog & Turnkey CLI"]
```

### Choose `OCFL/ocfl-java` if:
1. Your application runs on an existing **Java 11 or Java 17** LTS runtime.
2. Your application workflows strictly require **staged draft changes / in-progress revisions** via the **Mutable HEAD** extension (Extension 0005).
3. You specifically prefer a bespoke **AWS CRT and Transfer Manager client** integration (`ocfl-java-aws`) over standard NIO.2 S3 filesystem providers.

### Choose `gocfl-core` (`gocfl-java`) if:
1. You are developing on **Java 21+** and want to leverage **Virtual Threads** and non-blocking streaming concurrency (`gocfl-utils`).
2. You need **direct streaming writes** without configuring and managing a secondary `workDir` on the same physical volume.
3. You want **enterprise distributed locking** with broad database support (`PostgreSQL`, `MariaDB/MySQL`, `SQLite`, `H2`, `Oracle`) or **Redis** (`RedisObjectLock`).
4. You need **S3 object storage support** (`s3://` URIs) via standard Java NIO.2 SPI without staging disk requirements.
5. You want **high-performance caching & cloud metadata stores** (`InMemoryInventoryCache`, `RedisInventoryCache`, `DbObjectMetadataStore`) aligned with OAIS archival catalog best practices.
6. You need **advanced extension hooks** (stream transformation, content path rewriting, fixity injection, lifecycle events).
7. You require advanced community layouts such as **`0010` (Differential N-Tuple)**, **`0011` (Direct Clean Path)**, or **`0012` (Hash & No-Prefix ID)**.
8. You need **in-depth specification validation** with complete error catalogs (`E000`–`E112`), version remapping, and formatted diagnostic reporting.
9. You need a ready-to-use **Command-Line Interface (`gocfl-cli`)** for operations, scripting, and parity with the Go [`gocfl`](https://github.com/ocfl-archive/gocfl) ecosystem.
