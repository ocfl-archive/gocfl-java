# OCFL Integration Tests Architecture & Test Suites

## Overview

The `gocfl-java` test suite incorporates comprehensive end-to-end integration tests that validate the interaction of all subsystems across `gocfl-utils` and `gocfl-core`:
- **Storage Root Lifecycle & Discovery**: Managing multi-object hierarchies across OCFL 1.0, 1.1, and prepared 2.0 stubs.
- **Object Mutation & Deduplication**: Multi-version mutations (add, modify, delete, rename, restore) with content-addressable storage.
- **Cryptographic Streaming & Fixities**: Multi-digest calculation (SHA-512, SHA-256, MD5, SHA-1) using virtual threads and pipes.
- **Specification Compliance & Fault Injection**: Negative testing of corrupted payloads, broken sidecars, missing declarations, and sequence gaps.
- **Virtual File Systems (`filesystem-java`)**: Pure in-memory (`MemoryFileSystem`) and cross-filesystem execution.
- **Extension SPI & Layout Hooks**: Dynamic extension registration, execution, and layout mapping.
- **Concurrency & Virtual Threads**: Stress testing with Java 21 `Thread.ofVirtual()`.
- **Metadata History & Anonymization**: Complete audit logging and GDPR-compliant UUID obfuscation.

```mermaid
graph TD
    subgraph "gocfl-java System Architecture"
        UTILS["gocfl-utils<br/>(Checksums & Concurrency)"]
        CORE["gocfl-core<br/>(StorageRoot, Object, Inventory)"]
        EXT["Extensions & Layouts<br/>(Initial, Manager, PairTree)"]
        FACADE["Ocfl High-Level Facade"]
    end

    subgraph "Integration Test Suites (org.objectspace.gocfl.integration)"
        IT1["1. ObjectLifecycleIntegrationTest<br/>(v1→v2→v3→v4 Deduplication & Extraction)"]
        IT2["2. StorageRootIntegrationTest<br/>(1.0/1.1 Roots & 2.0 Draft Stubs)"]
        IT3["3. FixityAndChecksumIntegrationTest<br/>(Multi-Digest Streaming & Fixity Validation)"]
        IT4["4. ValidationFaultInjectionIntegrationTest<br/>(Bitflip, Sidecar & Namaste Sabotage)"]
        IT5["5. VirtualFileSystemIntegrationTest<br/>(MemoryFileSystem In-Memory & Cross-FS Export)"]
        IT6["6. ExtensionFrameworkIntegrationTest<br/>(PairTree SPI & ExtensionManager)"]
        IT7["7. ConcurrentWorkloadIntegrationTest<br/>(Java 21 Virtual Threads High-Concurrency)"]
        IT8["8. MetadataAndObfuscationIntegrationTest<br/>(File History & UUID Anonymization)"]
    end

    UTILS --> CORE
    EXT --> CORE
    CORE --> FACADE

    FACADE --> IT1
    FACADE --> IT2
    FACADE --> IT3
    FACADE --> IT4
    FACADE --> IT5
    FACADE --> IT6
    FACADE --> IT7
    FACADE --> IT8
```

---

## Detailed Test Suites

### 1. `ObjectLifecycleIntegrationTest`
**Location:** `org.objectspace.gocfl.integration.ObjectLifecycleIntegrationTest`  
**Purpose:** Validates the end-to-end evolution of an OCFL object over four consecutive versions.

```mermaid
sequenceDiagram
    autonumber
    actor Test as Integration Test
    participant Obj as OcflObject
    participant VW as VersionWriter
    participant Inv as Inventory
    participant Disk as Physical Storage

    Test->>Obj: Ocfl.initObject(v1.1, SHA512)
    Note over Obj,Disk: 0=ocfl_object_1.1 written
    
    Test->>VW: startUpdate("v1 init")
    VW->>Disk: write doc1.txt, manual.pdf, logo.png
    VW->>Inv: commit v1
    Test->>Test: Validate v1 (OK)

    Test->>VW: startUpdate("v2 updates")
    VW->>Disk: modify doc1.txt, add settings.json
    VW->>Inv: delete logo.png, rename manual.pdf -> user_guide.pdf
    VW->>Inv: commit v2
    Test->>Test: Verify no duplicate payload written for user_guide.pdf

    Test->>VW: startUpdate("v3 restore")
    VW->>Inv: restore logo.png
    VW->>Inv: commit v3
    Test->>Test: Verify logo.png reuses v1 payload hash (Deduplication)

    Test->>VW: startUpdate("v4 backup copy")
    VW->>Inv: add archive/logo_backup.png (same content)
    VW->>Inv: commit v4
    Test->>Test: Verify both paths share identical digest in manifest

    Test->>Disk: Extract v1, v2, v3, v4 to isolated directories
    Test->>Test: Verify byte-for-byte correctness per version tree
```

#### Key Verifications:
- **Deduplication:** When a file is renamed (`docs/manual.pdf` $\rightarrow$ `docs/user_guide.pdf`), restored from previous versions, or duplicated under a new path (`archive/logo_backup.png`), no redundant physical files are created in subsequent `vX/content/` directories.
- **Isolated Extraction:** Calling `Ocfl.extract(objectDir, extractDir, VersionNumber.of(N))` precisely reconstructs the file tree as of version $N$.

---

### 2. `StorageRootIntegrationTest`
**Location:** `org.objectspace.gocfl.integration.StorageRootIntegrationTest`  
**Purpose:** Verifies multi-version storage root bootstrapping and deep object discovery.

#### Key Verifications:
- **Version Compatibility:** Initializing storage roots across standard OCFL 1.0 (`0=ocfl_1.0`), OCFL 1.1 (`0=ocfl_1.1`), and prepared draft 2.0 stubs (`0=ocfl_2.0`).
- **Hierarchy Discovery:** Populates objects across flat roots, single-level subfolders (`department_a/obj-002`), and deeply nested directory trees (`archives/2026/q4/obj-003`). `storageRoot.getObjectFolders()` recursively scans and returns all 4 object paths.
- **Automatic Version Detection:** Loads and validates each discovered object dynamically using `Ocfl.detectObjectVersion()`.

---

### 3. `FixityAndChecksumIntegrationTest`
**Location:** `org.objectspace.gocfl.integration.FixityAndChecksumIntegrationTest`  
**Purpose:** Tests the integration between `gocfl-utils` multi-hash streaming and `gocfl-core` fixity validation.

#### Key Verifications:
- **Simultaneous Checksum Generation:** `ChecksumOutputStream` calculates `SHA-512` (primary), `SHA-256`, `MD5`, and `SHA-1` in a single streaming pass.
- **Fixity Block Persistence:** Fixities are serialized into `inventory.json` under `"fixity": { "sha256": {...}, "md5": {...}, "sha1": {...} }`.
- **Validation & Corruption Detection:** Correct fixities pass validation; intentional hash corruption in the fixity block is immediately detected with `ErrorCode.E056`.

---

### 4. `ValidationFaultInjectionIntegrationTest`
**Location:** `org.objectspace.gocfl.integration.ValidationFaultInjectionIntegrationTest`  
**Purpose:** Validates error reporting against malicious or corrupted OCFL objects.

#### Fault Injection Test Matrix:

| Test Scenario | Fault Injected | Expected Error Code | Description |
| :--- | :--- | :--- | :--- |
| **Payload Corruption** | Byte alteration in `v1/content/data/fileA.txt` | `ErrorCode.E092` | Payload content digest mismatch |
| **Sidecar Corruption** | Overwrite `inventory.json.sha512` with invalid hash | `ErrorCode.E060` | Sidecar digest does not match inventory |
| **Missing Namaste** | Delete `0=ocfl_object_1.1` from object root | `ErrorCode.E003` / `E001` | Object conformance declaration missing |
| **Corrupted Namaste** | Write invalid text in `0=ocfl_object_1.1` | `ErrorCode.E007` | Conformance declaration content mismatch |
| **Version Directory Gap** | Delete `v1` folder while keeping `v2` on disk | `ErrorCode.E008` / `E010` | Version directory missing on disk / sequence gap |
| **Forbidden Root Entries** | Create `unauthorized.tmp` and `unauthorized_dir/` | `ErrorCode.E001` | Forbidden file or directory in object root |

---

### 5. `VirtualFileSystemIntegrationTest`
**Location:** `org.objectspace.gocfl.integration.VirtualFileSystemIntegrationTest`  
**Purpose:** Demonstrates serverless / in-memory execution using `MemoryFileSystem` (`filesystem-memory`).

#### Key Verifications:
- **Pure In-Memory Lifecycle:** Creates a storage root and multiple objects inside `new MemoryFileSystem()`, writes versions, commits inventories, and performs full validations without touching local storage disks.
- **Cross-FileSystem Extraction:** Streams and extracts files directly from an in-memory virtual filesystem to a physical disk directory (`Ocfl.extract(memFS, diskPath, version)`).

---

### 6. `ExtensionFrameworkIntegrationTest`
**Location:** `org.objectspace.gocfl.integration.ExtensionFrameworkIntegrationTest`  
**Purpose:** Validates custom extension development, registration, layout translation, and manager orchestration.

#### Key Verifications:
- **Custom PairTree Extension:** Implements `Extension` and `ExtensionStorageRootPath` to translate IDs (e.g. `urn:pairtree:ab12cd34`) to PairTree directory paths (`pairtree_root/ab/12/cd/34/ab12cd34`).
- **Persistence & Loading:** Writes `config.json` and `ocfl_layout.json`, loads the extension via `ExtensionFactory.loadExtensionFile()`, and verifies hook dispatching via `GocflExtensionManager`.

---

### 7. `ConcurrentWorkloadIntegrationTest`
**Location:** `org.objectspace.gocfl.integration.ConcurrentWorkloadIntegrationTest`  
**Purpose:** Verifies thread safety and virtual thread scalability under Java 21.

#### Key Verifications:
- **Virtual Threads Executor:** Spawns 20 concurrent tasks using `Executors.newVirtualThreadPerTaskExecutor()`.
- **Parallel Object Mutations:** Simultaneously initializes, writes $v_1$ and $v_2$, validates, extracts metadata, and exports files for 20 independent objects inside a shared storage root.

---

### 8. `MetadataAndObfuscationIntegrationTest`
**Location:** `org.objectspace.gocfl.integration.MetadataAndObfuscationIntegrationTest`  
**Purpose:** Validates structured metadata extraction, file history analysis, and GDPR-compliant anonymization.

#### Key Verifications:
- **File History Tracking:** Resolves file lifecycles across versions through `FileMetadata` (`internalName` and `versionName` maps).
- **GDPR Obfuscation:** `metadata.obfuscate()` masks sensitive object IDs, file paths, author names, and email addresses with deterministic UUIDs while keeping cryptographic digests and version counters intact for auditing.

---

## Running the Integration Tests

### Run all tests across all modules
```powershell
.\mvnw.cmd clean test
```

### Run only integration tests in `gocfl-core`
```powershell
.\mvnw.cmd test -pl :gocfl-core -Dtest="org.objectspace.gocfl.integration.*"
```

### Run a specific integration test
```powershell
.\mvnw.cmd test -pl :gocfl-core -Dtest="ObjectLifecycleIntegrationTest"
```
