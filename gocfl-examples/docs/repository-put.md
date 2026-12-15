# Repository Put Object Example (`RepositoryPutExample`)

Demonstrates ingesting an entire local directory into an **OCFL Repository** using `repo.putObject(...)`.

---

## Overview

`putObject` is the simplest way to deposit a dataset or folder into an OCFL object. It handles both initial ingestion and snapshot updates:
- **If the object does not exist**: Automatically initializes the OCFL object directory, creates the root Namaste declaration (`0=ocfl_object_1.1`), computes SHA-512 hashes for all files, and writes `v1/content/` along with `inventory.json`.
- **If the object already exists**: Calculates diffs against the previous version, writes new/modified files into `vN/content/`, preserves unchanged files via content address deduplication in the manifest, and updates `inventory.json`.

```mermaid
graph TD
    subgraph "Local Ingest Source"
        SrcDir["./my-data/<br/>├── README.md<br/>├── data/records.csv<br/>└── metadata/catalog.json"]
    end

    subgraph "putObject Process"
        Scan["1. Recursive Directory Scan"]
        Digest["2. Compute SHA-512 Digest per File"]
        Deduplicate["3. Compare with Existing Manifest (Deduplication)"]
        Commit["4. Commit Version Directory & Update inventory.json"]
    end

    subgraph "OCFL Storage Root (Destination)"
        Obj["my-repository/item-001/<br/>├── 0=ocfl_object_1.1<br/>├── inventory.json<br/>├── inventory.json.sha512<br/>└── v1/<br/>    └── content/<br/>        ├── README.md<br/>        ├── data/records.csv<br/>        └── metadata/catalog.json"]
    end

    SrcDir --> Scan
    Scan --> Digest
    Digest --> Deduplicate
    Deduplicate --> Commit
    Commit --> Obj
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as RepositoryPutExample
    participant Repo as OcflRepository
    participant Lock as ObjectLock
    participant Obj as OcflObject
    participant Inv as Inventory & Manifest

    Dev->>Ex: run -path ./my-repository -id item-001 -source ./my-data
    Ex->>Repo: putObject("item-001", sourcePath, versionInfo)
    Repo->>Lock: lock("item-001")
    Repo->>Obj: loadOrCreate("item-001")
    Repo->>Inv: stage directory files & hashes
    Repo->>Obj: commitVersion(v1)
    Obj-->>Repo: Version committed
    Repo->>Lock: unlock("item-001")
    Repo-->>Ex: Ingestion complete
    Ex->>Repo: describeObject("item-001")
    Repo-->>Ex: ObjectDetails (headVersion: v1, fileCount: 3)
    Ex->>Dev: Print summary & manifest hashes
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.repository;

import org.objectspace.gocfl.ocfl.repository.ObjectDetails;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;

import java.nio.file.Path;

public class RepositoryPutExample {

    public static void main(String[] args) throws Exception {
        Path repoPath = Path.of("./my-repository");
        String objectId = "item-001";
        Path sourceDir = Path.of("./my-data");

        try (OcflRepository repository = OcflRepository.of(repoPath)) {
            // Commit directory snapshot with provenance metadata
            VersionInfo versionInfo = VersionInfo.of(
                    "Deposit research dataset",
                    "Archivist Alice",
                    "mailto:alice@example.org"
            );

            repository.putObject(objectId, sourceDir, versionInfo);

            // Verify object state
            ObjectDetails details = repository.describeObject(objectId);
            System.out.println("Object ID    : " + details.objectId());
            System.out.println("Head Version : " + details.headVersion());
            System.out.println("Total Files  : " + details.getFileCount());

            details.files().forEach((path, hash) ->
                    System.out.println("  - " + path + " -> " + hash));
        }
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryPutExample" `
    -Dexec.args="-path ./my-repository -id item-001"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root directory. |
| `-id <object_id>` | `item-001` | Unique OCFL Object Identifier. |
| `-source <dir>` | *(Generated sample)* | Local directory containing files to ingest. |
| `-message <msg>` | `Ingest directory payload...` | Commit message describing the deposit. |
| `-user <name>` | `Archivist Alice` | Name of the committer. |
| `-address <uri>` | `mailto:alice@example.org` | Contact address/URI of the committer. |
