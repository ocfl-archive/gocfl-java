# gocfl-examples

Runnable examples, quickstarts, and integration walkthroughs for **gocfl-java** using modern Java 21+.

---

## Architecture Overview

`gocfl-java` provides two complementary API layers:
1. **Low-Level Core API (`Ocfl`, `StorageRoot`, `OcflObject`, `VersionWriter`)**: Fine-grained, direct control over storage roots, object structures, Namaste files, and version writer sessions.
2. **High-Level Repository Facade (`OcflRepository`, `ObjectUpdater`)**: Developer-friendly, high-level abstraction managing automatic routing, thread-safe object locking, staged transactional updates, and direct content I/O.

```mermaid
graph TD
    subgraph "High-Level Repository API (OcflRepository)"
        R1["RepositoryInitExample<br/>(Initialize/Load Repository)"] --> R2["RepositoryPutExample<br/>(Ingest Directory / Auto-create)"]
        R2 --> R3["RepositoryUpdateExample<br/>(Staged Mutations & Fixity)"]
        R3 --> R4["RepositoryReadExample<br/>(Direct Read & Extraction)"]
        R3 --> R5["RepositoryInspectExample<br/>(List, Describe, Validate)"]
        R3 --> R6["RepositoryPurgeExample<br/>(Clean Object Deletion)"]
        
        subgraph "Repository All-In-One"
            RL["RepositoryLifecycleExample<br/>(Full Repository Lifecycle)"]
        end
    end

    subgraph "Low-Level Core API (StorageRoot & OcflObject)"
        SR["StorageRootInitExample<br/>(Initialize Storage Root)"] --> OA["ObjectAddExample<br/>(Create Object & v1)"]
        OA --> OU["ObjectUpdateExample<br/>(Mutate Files & v2)"]
        OU --> OV["ObjectValidateExample<br/>(Validate Spec Compliance)"]
        OU --> OE["ObjectExtractExample<br/>(Extract Version Content)"]
        OU --> OM["ObjectMetadataExample<br/>(Inspect Inventory & Hashes)"]
        
        subgraph "Core All-In-One"
            FC["FullLifecycleCreateExample<br/>(StorageRoot + Object + v1 + Validation)"]
        end
    end
```

---

## Available Examples & Documentation

Every example has a dedicated, in-depth Markdown documentation guide with Mermaid diagrams, code walkthroughs, and CLI flags:

### 1. High-Level `OcflRepository` Examples

| Example Class | Documentation Guide | Description |
|---|---|---|
| **`RepositoryInitExample`** | [**docs/repository-init.md**](docs/repository-init.md) | Initializes or loads an `OcflRepository` using the builder and validates root conformance. |
| **`RepositoryPutExample`** | [**docs/repository-put.md**](docs/repository-put.md) | Ingests an entire directory into an object with automatic object bootstrapping and versioning. |
| **`RepositoryUpdateExample`** | [**docs/repository-update.md**](docs/repository-update.md) | Performs granular staged updates (add, stream, rename, remove, fixity) via `ObjectUpdater`. |
| **`RepositoryReadExample`** | [**docs/repository-read.md**](docs/repository-read.md) | Reads file contents directly as strings/bytes/streams and extracts version payloads to disk. |
| **`RepositoryInspectExample`** | [**docs/repository-inspect.md**](docs/repository-inspect.md) | Lists objects, displays version history and manifest digests (`ObjectDetails`), and validates spec compliance. |
| **`RepositoryPurgeExample`** | [**docs/repository-purge.md**](docs/repository-purge.md) | Permanently deletes an object and its folder hierarchy from the repository. |
| **`RepositoryLifecycleExample`** | [**docs/repository-lifecycle.md**](docs/repository-lifecycle.md) | Complete end-to-end repository lifecycle walkthrough (init, put, update, read, inspect, validate, extract, purge). |

### 2. Low-Level Core API Examples

| Example Class | Documentation Guide | Description |
|---|---|---|
| **`StorageRootInitExample`** | [**docs/storageroot-init.md**](docs/storageroot-init.md) | Initializes a new OCFL Storage Root directory (`0=ocfl_1.1`). |
| **`ObjectAddExample`** | [**docs/object-add.md**](docs/object-add.md) | Bootstraps a new OCFL Object and commits initial files in Version 1 (`v1`). |
| **`ObjectUpdateExample`** | [**docs/object-update.md**](docs/object-update.md) | Updates an existing object with file renames, deletions, and new files in Version 2 (`v2`). |
| **`ObjectValidateExample`** | [**docs/object-validate.md**](docs/object-validate.md) | Validates an OCFL Object against the OCFL Specification (Namaste, digests, sidecars). |
| **`ObjectExtractExample`** | [**docs/object-extract.md**](docs/object-extract.md) | Extracts files from an OCFL Object version into a destination directory. |
| **`ObjectMetadataExample`** | [**docs/object-metadata.md**](docs/object-metadata.md) | Reads and formats structural and cryptographic metadata from `inventory.json`. |
| **`FullLifecycleCreateExample`** | [**docs/full-lifecycle-create.md**](docs/full-lifecycle-create.md) | Complete end-to-end lifecycle walkthrough from storage root initialization to object validation. |

---

## How to Run

### 1. In Your IDE (IntelliJ IDEA / Eclipse)
Right-click on any example class (or click the green **Run** icon next to `public static void main`) and select **Run '...main()'**.

---

### 2. Using Maven Wrapper (`mvnw`)

Execute any example directly from the command line using `exec:java`:

#### Running `OcflRepository` Examples

```powershell
# 1. Initialize or load an OCFL Repository
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryInitExample" `
    -Dexec.args="-path ./my-repository"

# 2. Ingest an entire directory as an object (v1)
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryPutExample" `
    -Dexec.args="-path ./my-repository -id item-001"

# 3. Apply staged updates (add, rename, remove, fixity) (v2)
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryUpdateExample" `
    -Dexec.args="-path ./my-repository -id item-001"

# 4. Read file content or extract version payload
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryReadExample" `
    -Dexec.args="-path ./my-repository -id item-001 -dest ./extracted-files"

# 5. Inspect repository objects, version history, and validation
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryInspectExample" `
    -Dexec.args="-path ./my-repository -id item-001"

# 6. Purge an object from the repository
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryPurgeExample" `
    -Dexec.args="-path ./my-repository -id item-001"

# 7. Run Complete Repository Lifecycle Walkthrough
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryLifecycleExample" `
    -Dexec.args="-path ./my-repository -id lifecycle-demo-001"
```

#### Running Low-Level Core API Examples

```powershell
# 1. Initialize a Storage Root
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.storageroot.StorageRootInitExample" `
    -Dexec.args="-path ./my-storage-root"

# 2. Create an Object and Commit Version 1
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectAddExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"

# 3. Update the Object to Version 2
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectUpdateExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"

# 4. Validate the Object
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectValidateExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"

# 5. Extract Object Files
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectExtractExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1 -dest ./extracted-files"

# 6. Display Object Metadata
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectMetadataExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"

# 7. Run Full Lifecycle Creation
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.create.FullLifecycleCreateExample" `
    -Dexec.args="-path ./my-storage-root -id demo-obj"
```

---

## Detailed Guides Index

For comprehensive walkthroughs, architectural sequence diagrams, and Java 21 code examples, see:
- [**Master Examples Guide (`docs/examples.md`)**](docs/examples.md)
- [**OcflRepository Initialization Guide (`docs/repository-init.md`)**](docs/repository-init.md)
- [**OcflRepository Put Object Guide (`docs/repository-put.md`)**](docs/repository-put.md)
- [**OcflRepository Update Object Guide (`docs/repository-update.md`)**](docs/repository-update.md)
- [**OcflRepository Read & Extract Guide (`docs/repository-read.md`)**](docs/repository-read.md)
- [**OcflRepository Inspect & Validate Guide (`docs/repository-inspect.md`)**](docs/repository-inspect.md)
- [**OcflRepository Purge Guide (`docs/repository-purge.md`)**](docs/repository-purge.md)
- [**OcflRepository Lifecycle Guide (`docs/repository-lifecycle.md`)**](docs/repository-lifecycle.md)
- [**Low-Level Core Examples Guides (`docs/storageroot-init.md`, etc.)**](docs/storageroot-init.md)
