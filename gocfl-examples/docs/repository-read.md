# Repository Read & Extract Example (`RepositoryReadExample`)

Demonstrates reading file contents and extracting version payloads from an **OCFL Repository**.

---

## Overview

`OcflRepository` offers multiple convenient methods for accessing object files across versions without manual path calculation or zip/tar unpacking:
- **`readString(id, [version], logicalPath)`**: Directly reads UTF-8 string content.
- **`readBytes(id, [version], logicalPath)`**: Directly loads byte arrays.
- **`readFile(id, [version], logicalPath, in -> ...)`**: Scoped functional reader that guarantees `InputStream` closure.
- **`openFile(id, [version], logicalPath)`**: Returns a raw `InputStream`.
- **`getObject(id, [version], destinationDirectory)`**: Exports all logical files for a specified version (or HEAD) to disk.

```mermaid
graph LR
    subgraph "OCFL Repository"
        Obj["Object: item-001<br/>(v1, v2)"]
    end

    subgraph "High-Level Access Methods"
        RS["readString(...) -> String"]
        RB["readBytes(...) -> byte[]"]
        RF["readFile(..., stream -> R) -> R"]
        OF["openFile(...) -> InputStream"]
        GO["getObject(..., destPath) -> Path"]
    end

    subgraph "Consumer"
        App["Application / Client"]
        Disk["Local Filesystem Directory"]
    end

    Obj --> RS --> App
    Obj --> RB --> App
    Obj --> RF --> App
    Obj --> OF --> App
    Obj --> GO --> Disk
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as RepositoryReadExample
    participant Repo as OcflRepository
    participant Inv as Inventory
    participant FS as Storage FS
    participant Dest as Local Destination

    Dev->>Ex: run -path ./my-repository -id item-001 -file docs/README.txt -dest ./extracted
    Ex->>Repo: readString("item-001", null, "docs/README.txt")
    Repo->>Inv: resolve content path for HEAD
    Repo->>FS: read bytes
    FS-->>Repo: bytes
    Repo-->>Ex: "UTF-8 String Content"
    Ex->>Dev: Print file content

    Ex->>Repo: getObject("item-001", null, destPath)
    Repo->>Inv: resolve all active file paths
    Repo->>Dest: write files to ./extracted/
    Dest-->>Repo: Complete
    Repo-->>Ex: Extraction finished
    Ex->>Dev: Print extracted file list
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.repository;

import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;

import java.nio.file.Path;

public class RepositoryReadExample {

    public static void main(String[] args) throws Exception {
        Path repoPath = Path.of("./my-repository");
        String objectId = "item-001";

        try (OcflRepository repository = OcflRepository.of(repoPath)) {
            // 1. Read latest version of a file as a string
            String headContent = repository.readString(objectId, "docs/README.txt");
            System.out.println("HEAD Content: " + headContent);

            // 2. Read historical v1 version of a file
            String v1Content = repository.readString(objectId, VersionNumber.V1, "README.md");
            System.out.println("v1 Content: " + v1Content);

            // 3. Functional scoped stream reading
            long byteCount = repository.readFile(objectId, "docs/README.txt", in -> in.readAllBytes().length);
            System.out.println("Read bytes: " + byteCount);

            // 4. Extract entire HEAD version to disk
            Path extractDir = Path.of("./extracted-files");
            repository.getObject(objectId, extractDir);
            System.out.println("Extracted HEAD files to: " + extractDir);
        }
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryReadExample" `
    -Dexec.args="-path ./my-repository -id item-001 -dest ./extracted-files"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root directory. |
| `-id <object_id>` | `item-001` | Unique OCFL Object Identifier. |
| `-file <path>` | *(Auto-detect)* | Logical file path inside the object to read. |
| `-dest <path>` | *(Temp dir)* | Local destination directory for extracting version payload. |
| `-version <v>` | `HEAD` | Specific version number to read/extract (e.g. `v1`, `v2`). |
