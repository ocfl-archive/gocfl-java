# Object Creation & Version 1 Example (`ObjectAddExample`)

Demonstrates how to create and initialize a new **OCFL Object** and add initial files (Version 1 / `v1`) using low-level core APIs.

---

## Overview

Creates an OCFL object folder, places the root object Namaste declaration (`0=ocfl_object_1.1`), writes the initial payload files into `v1/content/`, computes cryptographic checksums, and generates `inventory.json` with its sidecar file.

```mermaid
graph TD
    Obj["OCFL Object Directory (./my-storage-root/my-object-1/)"]
    Namaste["0=ocfl_object_1.1<br/>(Namaste Object Conformance Declaration)"]
    Inv["inventory.json<br/>(Object Root Inventory)"]
    Sidecar["inventory.json.sha512<br/>(Sidecar Checksum File)"]
    V1["v1/<br/>├── inventory.json<br/>├── inventory.json.sha512<br/>└── content/<br/>    ├── file1.txt<br/>    ├── docs/note.md<br/>    └── config.json"]

    Obj --> Namaste
    Obj --> Inv
    Obj --> Sidecar
    Obj --> V1
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as ObjectAddExample
    participant Core as Ocfl
    participant Obj as OcflObject
    participant W as VersionWriter

    Dev->>Ex: run -path ./my-storage-root -id my-object-1
    Ex->>Core: initObject(objectPath, V1_1, "my-object-1", SHA512)
    Core->>Obj: create 0=ocfl_object_1.1
    Obj-->>Ex: OcflObject instance
    Ex->>Obj: startUpdate("Initial version", "GOCFL", "mailto:...")
    Obj-->>Ex: VersionWriter
    Ex->>W: addData(bytes, "file1.txt", ...)
    Ex->>W: addData(bytes, "docs/note.md", ...)
    Ex->>W: addData(bytes, "config.json", ...)
    Ex->>W: close() (try-with-resources)
    W->>Obj: commit version 1 (write v1/content, generate inventory.json)
    Obj-->>Ex: Committed
    Ex->>Dev: Print success message
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.object;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class ObjectAddExample {

    public static void main(String[] args) throws Exception {
        Path storageRootPath = Path.of("./my-storage-root");
        String objectId = "my-object-1";

        StorageRoot storageRoot = Ocfl.loadStorageRoot(storageRootPath);
        Path objectPath = storageRootPath.resolve(storageRoot.idToFolder(objectId));

        // Step 1: Initialize the OCFL Object structure
        OcflObject obj = Ocfl.initObject(objectPath, OcflVersion.V1_1, objectId, DigestAlgorithm.SHA512);

        // Step 2: Start a new version update (v1)
        try (VersionWriter writer = obj.startUpdate(
            "Initial version with three files",
            "GOCFL Admin",
            "mailto:admin@example.org",
            false
        )) {
            writer.addData("Hello OCFL".getBytes(StandardCharsets.UTF_8), "file1.txt", true, "", false, false);
            writer.addData("# Docs".getBytes(StandardCharsets.UTF_8), "docs/note.md", true, "", false, false);
            writer.addData("{\"status\":\"active\"}".getBytes(StandardCharsets.UTF_8), "config.json", true, "", false, false);
        }

        System.out.println("Committed version v1 for object: " + objectId);
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectAddExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root. |
| `-id <object_id>` | `my-object-id` | Identifier of the new OCFL object. |
| `-objectpath <path>` | *(Optional)* | Direct path to the object folder (bypasses storage root). |
