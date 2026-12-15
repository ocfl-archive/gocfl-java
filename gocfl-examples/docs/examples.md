# OCFL Examples Master Guide

This guide provides an architectural overview and comprehensive walkthrough for running OCFL operations in **gocfl-java** (Java 21+).

---

## Architecture & API Overview

`gocfl-java` provides two complementary developer experiences:
1. **High-Level `OcflRepository` Facade**: High-level repository abstraction managing automatic folder routing, concurrent object locking, transactional staged commits, and direct file streaming.
2. **Low-Level Core API**: Granular control over storage roots, Namaste declaration files, inventory writers, and verification routines.

```mermaid
graph TD
    subgraph "High-Level Repository API"
        R_Init["1. RepositoryInitExample<br/>(Init / Load Repository)"] --> R_Put["2. RepositoryPutExample<br/>(Ingest Directory / v1)"]
        R_Put --> R_Upd["3. RepositoryUpdateExample<br/>(Staged Mutations & Fixities / v2)"]
        R_Upd --> R_Read["4. RepositoryReadExample<br/>(Direct Read & Extraction)"]
        R_Upd --> R_Insp["5. RepositoryInspectExample<br/>(Describe, History, Validation)"]
        R_Upd --> R_Purg["6. RepositoryPurgeExample<br/>(Clean Object Deletion)"]
        
        subgraph "Repository All-In-One"
            R_Life["RepositoryLifecycleExample<br/>(Full Lifecycle Pipeline)"]
        end
    end

    subgraph "Low-Level Core API"
        C_SR["1. StorageRootInitExample<br/>(Storage Root Setup)"] --> C_Add["2. ObjectAddExample<br/>(Bootstrap & Ingest v1)"]
        C_Add --> C_Upd["3. ObjectUpdateExample<br/>(Version Mutations / v2)"]
        C_Upd --> C_Val["4. ObjectValidateExample<br/>(Spec Validation)"]
        C_Upd --> C_Ext["5. ObjectExtractExample<br/>(Extract Version Content)"]
        C_Upd --> C_Meta["6. ObjectMetadataExample<br/>(Inspect Inventory & Manifest)"]
        
        subgraph "Core All-In-One"
            C_Life["FullLifecycleCreateExample<br/>(StorageRoot + Object + v1 + Validation)"]
        end
    end
```

---

## Detailed Example Documentation (1 Markdown per Example)

Each example has a dedicated, self-contained Markdown guide with architectural diagrams, sequence diagrams, code explanations, and CLI options:

### High-Level `OcflRepository` Guides
- [**`RepositoryInitExample` Guide (`repository-init.md`)**](repository-init.md) — Initialize/load repository, configure builder, and validate storage root.
- [**`RepositoryPutExample` Guide (`repository-put.md`)**](repository-put.md) — Ingest entire directory trees into an object with auto-initialization.
- [**`RepositoryUpdateExample` Guide (`repository-update.md`)**](repository-update.md) — Perform granular staged mutations (add, stream, rename, remove, auxiliary fixity).
- [**`RepositoryReadExample` Guide (`repository-read.md`)**](repository-read.md) — Read file contents directly as strings, byte arrays, or streams; extract version payloads.
- [**`RepositoryInspectExample` Guide (`repository-inspect.md`)**](repository-inspect.md) — List objects, inspect version history timelines and manifest digests, validate objects.
- [**`RepositoryPurgeExample` Guide (`repository-purge.md`)**](repository-purge.md) — Permanently delete objects and clean up layout paths safely.
- [**`RepositoryLifecycleExample` Guide (`repository-lifecycle.md`)**](repository-lifecycle.md) — End-to-end repository walkthrough covering all stages.

### Low-Level Core API Guides
- [**`StorageRootInitExample` Guide (`storageroot-init.md`)**](storageroot-init.md) — Initialize storage root and write `0=ocfl_1.1`.
- [**`ObjectAddExample` Guide (`object-add.md`)**](object-add.md) — Bootstrap an OCFL Object and commit Version 1 (`v1`).
- [**`ObjectUpdateExample` Guide (`object-update.md`)**](object-update.md) — Forward-only version evolution with content deduplication (`v2`).
- [**`ObjectValidateExample` Guide (`object-validate.md`)**](object-validate.md) — Verify object compliance against OCFL validation codes.
- [**`ObjectExtractExample` Guide (`object-extract.md`)**](object-extract.md) — Export version files to a destination folder.
- [**`ObjectMetadataExample` Guide (`object-metadata.md`)**](object-metadata.md) — Read and format metadata from `inventory.json`.
- [**`FullLifecycleCreateExample` Guide (`full-lifecycle-create.md`)**](full-lifecycle-create.md) — End-to-end low-level lifecycle from root creation to validation.

---

## High-Level `OcflRepository` Execution Flow

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Repo as OcflRepository
    participant Upd as ObjectUpdater
    participant Val as Validator

    Note over Dev,Repo: 1. Ingest Directory (v1)
    Dev->>Repo: putObject("item-001", sourceDir, versionInfo)
    Repo-->>Dev: Version 1 committed (v1/content/..., inventory.json)

    Note over Dev,Repo: 2. Staged Transactional Update (v2)
    Dev->>Repo: updateObject("item-001", v2Info, updater -> {...})
    Repo->>Upd: addData("...", "docs/summary.txt")
    Repo->>Upd: renameFile("old.txt", "new.txt")
    Repo->>Upd: removeFile("obsolete.csv")
    Repo-->>Dev: Version 2 committed (v2/content/..., deduplicated manifest)

    Note over Dev,Repo: 3. Direct Content Access & Inspection
    Dev->>Repo: readString("item-001", "docs/summary.txt")
    Repo-->>Dev: "Summary text..."
    Dev->>Repo: describeObject("item-001")
    Repo-->>Dev: ObjectDetails (head: v2, files: 3, versions: 2)

    Note over Dev,Repo: 4. Conformance & Cleanup
    Dev->>Repo: validateObject("item-001")
    Repo->>Val: verify Namaste, digests & sidecars
    Val-->>Dev: VALID
    Dev->>Repo: purgeObject("item-001")
    Repo-->>Dev: Object permanently removed
```

---

## Quick Reference CLI Commands

```powershell
# ==============================================================================
# OcflRepository Examples
# ==============================================================================

# Initialize or load an OCFL Repository
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryInitExample" `
    -Dexec.args="-path ./my-repository"

# Ingest directory (v1)
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryPutExample" `
    -Dexec.args="-path ./my-repository -id item-001"

# Stage mutations (v2)
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryUpdateExample" `
    -Dexec.args="-path ./my-repository -id item-001"

# Read file directly or extract to folder
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryReadExample" `
    -Dexec.args="-path ./my-repository -id item-001 -dest ./extracted-files"

# Inspect metadata & history
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryInspectExample" `
    -Dexec.args="-path ./my-repository -id item-001"

# Purge object
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryPurgeExample" `
    -Dexec.args="-path ./my-repository -id item-001"

# Full repository lifecycle demo
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryLifecycleExample" `
    -Dexec.args="-path ./my-repository -id lifecycle-demo-001"
```
