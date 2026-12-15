# Object Mutation & Version Update Example (`ObjectUpdateExample`)

Demonstrates updating an existing **OCFL Object** to Version 2 (`v2`) with file renames, deletions, additions, and content deduplication.

---

## Overview

In OCFL, version updates are strictly forward-only and content-addressed:
- **Renames**: Change the logical path mapping in the new version state block without re-copying the payload bytes.
- **Deletions**: Omit the logical path from the new version state block while preserving historical bytes in previous version directories.
- **Additions**: Write new content files into `v2/content/` and register their digests in the manifest.

```mermaid
graph TD
    subgraph "Version 1 Inventory State"
        v1_1["file1.txt (hash: A)"]
        v1_2["docs/note.md (hash: B)"]
        v1_3["config.json (hash: C)"]
    end

    subgraph "Mutations Staged"
        M_Rename["renameFile('file1.txt', 'README.txt')"]
        M_Delete["deleteFile('docs/note.md')"]
        M_Add["addData('notes/summary.txt', hash: D)"]
        M_Update["addData('config.json', hash: E)"]
    end

    subgraph "Version 2 Inventory State"
        v2_1["README.txt -> hash: A (Deduplicated)"]
        v2_2["notes/summary.txt -> hash: D (In v2/content)"]
        v2_3["config.json -> hash: E (In v2/content)"]
    end

    v1_1 --> M_Rename --> v2_1
    v1_2 --> M_Delete
    M_Add --> v2_2
    M_Update --> v2_3
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as ObjectUpdateExample
    participant Core as Ocfl
    participant Obj as OcflObject
    participant W as VersionWriter

    Dev->>Ex: run -path ./my-storage-root -id my-object-1
    Ex->>Core: loadObject(objectPath)
    Core-->>Ex: OcflObject (HEAD: v1)
    Ex->>Obj: startUpdate("Updating object", "GOCFL", "mailto:...")
    Obj-->>Ex: VersionWriter
    Ex->>W: renameFile("file1.txt", "README.txt")
    Ex->>W: deleteFile("docs/note.md")
    Ex->>W: addData(bytes, "notes/summary.txt", ...)
    Ex->>W: addData(bytes, "config.json", ...)
    Ex->>W: close() (try-with-resources)
    W->>Obj: commit version 2 (write v2/content, update inventory.json)
    Obj-->>Ex: Committed v2
    Ex->>Dev: Print success message
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.object;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class ObjectUpdateExample {

    public static void main(String[] args) throws Exception {
        Path storageRootPath = Path.of("./my-storage-root");
        String objectId = "my-object-1";

        StorageRoot storageRoot = Ocfl.loadStorageRoot(storageRootPath);
        Path objectPath = storageRootPath.resolve(storageRoot.idToFolder(objectId));

        // Step 1: Load existing object
        OcflObject obj = Ocfl.loadObject(objectPath);

        // Step 2: Stage mutations for Version 2 (v2)
        try (VersionWriter writer = obj.startUpdate(
            "Updating object: renaming, removing, and adding files",
            "GOCFL Admin",
            "mailto:admin@example.org",
            false
        )) {
            // Rename file (content reused from v1)
            writer.renameFile("file1.txt", "README.txt");

            // Delete file from logical state
            writer.deleteFile("docs/note.md");

            // Add new file
            writer.addData("Summary of project changes".getBytes(StandardCharsets.UTF_8), "notes/summary.txt", true, "", false, false);

            // Overwrite existing file with new content
            writer.addData("{\"status\":\"active\",\"version\":2}".getBytes(StandardCharsets.UTF_8), "config.json", true, "", false, false);
        }

        System.out.println("Updated object to version v2.");
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectUpdateExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root. |
| `-id <object_id>` | `my-object-id` | Identifier of the existing OCFL object to update. |
