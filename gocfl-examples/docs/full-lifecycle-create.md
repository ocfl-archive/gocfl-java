# Full Lifecycle Creation Example (`FullLifecycleCreateExample`)

Demonstrates an end-to-end, all-in-one walkthrough using low-level core APIs from storage root initialization to object creation and validation.

---

## Overview

Walks through 5 sequential steps:
1. **Initialize Storage Root**: Creates the OCFL v1.1 storage root (`0=ocfl_1.1`).
2. **Calculate Object Path**: Uses the storage root layout to resolve the relative folder.
3. **Bootstrap Object Structure**: Creates Namaste object file (`0=ocfl_object_1.1`).
4. **Commit Version 1**: Adds multiple files and writes `inventory.json`.
5. **Specification Validation**: Confirms 100% compliance with the OCFL specification.

```mermaid
graph TD
    S1["1. Init Storage Root (Ocfl.initStorageRoot)"] --> S2["2. Compute Object Path (storageRoot.idToFolder)"]
    S2 --> S3["3. Bootstrap Object (Ocfl.initObject)"]
    S3 --> S4["4. Ingest Files & Commit v1 (writer.addData)"]
    S4 --> S5["5. Validate Object Compliance (Ocfl.validateObject)"]
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as FullLifecycleCreateExample
    participant Core as Ocfl
    participant SR as StorageRoot
    participant Obj as OcflObject
    participant Val as Validator

    Dev->>Ex: run -path ./my-storage-root -id demo-obj
    Ex->>Core: initStorageRoot(path, V1_1, SHA512)
    Core->>SR: write 0=ocfl_1.1
    Ex->>SR: idToFolder("demo-obj")
    SR-->>Ex: "demo-obj"
    Ex->>Core: initObject(objPath, V1_1, "demo-obj", SHA512)
    Core->>Obj: write 0=ocfl_object_1.1
    Ex->>Obj: startUpdate("Initial v1", ...)
    Ex->>Obj: addData("README.md", ...)
    Ex->>Obj: addData("data/info.txt", ...)
    Ex->>Obj: close() -> commit v1
    Ex->>Core: validateObject(objPath)
    Core->>Val: validate
    Val-->>Ex: ValidationStatus (isValid: true)
    Ex->>Dev: Print completed lifecycle summary
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.create;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class FullLifecycleCreateExample {

    public static void main(String[] args) throws Exception {
        Path storageRootPath = Path.of("./my-storage-root");
        String objectId = "demo-obj";

        // Step 1: Initialize Storage Root
        StorageRoot storageRoot = Ocfl.initStorageRoot(storageRootPath, OcflVersion.V1_1, DigestAlgorithm.SHA512);

        // Step 2: Resolve Object Path
        Path objectPath = storageRootPath.resolve(storageRoot.idToFolder(objectId));

        // Step 3: Bootstrap Object
        OcflObject obj = Ocfl.initObject(objectPath, OcflVersion.V1_1, objectId, DigestAlgorithm.SHA512);

        // Step 4: Commit Version 1
        try (VersionWriter writer = obj.startUpdate("Initial v1", "GOCFL Admin", "mailto:admin@example.org", false)) {
            writer.addData("# Readme".getBytes(StandardCharsets.UTF_8), "README.md", true, "", false, false);
            writer.addData("info".getBytes(StandardCharsets.UTF_8), "data/info.txt", true, "", false, false);
        }

        // Step 5: Validate
        ValidationStatus status = Ocfl.validateObject(objectPath);
        System.out.println("Object Valid: " + status.isValid());
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.create.FullLifecycleCreateExample" `
    -Dexec.args="-path ./my-storage-root -id demo-obj"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root. |
| `-id <object_id>` | `demo-lifecycle-obj` | Identifier of the new OCFL object. |
