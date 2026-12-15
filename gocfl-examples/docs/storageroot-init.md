# Storage Root Initialization Example (`StorageRootInitExample`)

Demonstrates how to initialize a new **OCFL Storage Root** on the local filesystem.

---

## Overview

An OCFL Storage Root is the root directory containing OCFL objects, Namaste conformance declarations, and layout configuration extensions.

```mermaid
graph TD
    Root["OCFL Storage Root Directory (./my-storage-root/)"]
    Namaste["0=ocfl_1.1<br/>(Namaste Specification Conformance Marker)"]
    Layout["ocfl_layout.json<br/>(Storage Root Layout Extension Specification)"]
    Extensions["extensions/<br/>(Extension Subdirectories)"]

    Root --> Namaste
    Root --> Layout
    Root --> Extensions
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as StorageRootInitExample
    participant Core as Ocfl
    participant SR as StorageRoot

    Dev->>Ex: run -path ./my-storage-root
    Ex->>Core: initStorageRoot(path, V1_1, SHA512)
    Core->>SR: create directory, write 0=ocfl_1.1
    SR-->>Ex: StorageRoot initialized
    Ex-> Dev: Print storage root path, version & Namaste file
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.storageroot;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.file.Path;

public class StorageRootInitExample {

    public static void main(String[] args) throws Exception {
        Path storageRootPath = Path.of("./my-storage-root").toAbsolutePath().normalize();

        // Initialize storage root with OCFL v1.1 and SHA-512 digest algorithm
        StorageRoot storageRoot = Ocfl.initStorageRoot(
            storageRootPath,
            OcflVersion.V1_1,
            DigestAlgorithm.SHA512
        );

        System.out.println("Storage Root Location : " + storageRootPath);
        System.out.println("OCFL Version          : " + storageRoot.getVersion().getVersion());
        System.out.println("Namaste Conformance   : " + storageRoot.getVersion().getStorageRootNamasteFileName());
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.storageroot.StorageRootInitExample" `
    -Dexec.args="-path ./my-storage-root"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Target directory for the new OCFL Storage Root. |
