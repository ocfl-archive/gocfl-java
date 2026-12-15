# Object Extraction Example (`ObjectExtractExample`)

Demonstrates extracting files from a specific version or the HEAD version of an **OCFL Object** to a destination directory.

---

## Overview

OCFL stores files across version content folders and maps them logically via the inventory state block. `Ocfl.extract(...)` resolves the state for the requested version, resolves deduplicated files from earlier version physical folders, and copies the clean logical directory tree to the target destination.

```mermaid
graph TD
    subgraph "OCFL Physical Storage"
        P1["v1/content/file1.txt"]
        P2["v2/content/notes/summary.txt"]
        P3["v2/content/config.json"]
    end

    subgraph "Logical State Mapping (v2)"
        L1["README.txt -> points to v1/content/file1.txt"]
        L2["notes/summary.txt -> points to v2/content/notes/summary.txt"]
        L3["config.json -> points to v2/content/config.json"]
    end

    subgraph "Extracted Destination Folder (./output/)"
        D1["README.txt"]
        D2["notes/summary.txt"]
        D3["config.json"]
    end

    P1 --> L1 --> D1
    P2 --> L2 --> D2
    P3 --> L3 --> D3
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as ObjectExtractExample
    participant Core as Ocfl
    participant Obj as OcflObject
    participant Dest as Target Directory

    Dev->>Ex: run -path ./my-storage-root -id my-object-1 -dest ./output
    Ex->>Core: extract(objectPath, destPath, VersionNumber.LATEST)
    Core->>Obj: loadObject(objectPath)
    Obj-->>Core: inventory.json state for HEAD
    Core->>Dest: write reconstructed logical files
    Dest-->>Core: Files written
    Core-->>Ex: Extraction complete
    Ex->>Dev: Print success message
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.object;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;

import java.nio.file.Path;

public class ObjectExtractExample {

    public static void main(String[] args) throws Exception {
        Path storageRootPath = Path.of("./my-storage-root");
        String objectId = "my-object-1";
        Path destPath = Path.of("./extracted-files");

        StorageRoot storageRoot = Ocfl.loadStorageRoot(storageRootPath);
        Path objectPath = storageRootPath.resolve(storageRoot.idToFolder(objectId));

        // Extract latest version (HEAD)
        Ocfl.extract(objectPath, destPath, VersionNumber.LATEST);

        System.out.println("Extracted HEAD files of '" + objectId + "' to: " + destPath);
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectExtractExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1 -dest ./extracted-files"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root. |
| `-id <object_id>` | `my-object-id` | Identifier of the OCFL object. |
| `-dest <path>` | *(Required)* | Destination directory where files will be written. |
| `-version <v>` | `latest` | Version number to extract (e.g. `v1`, `v2`, or `latest`). |
