# Repository Purge Object Example (`RepositoryPurgeExample`)

Demonstrates permanently purging (deleting) an OCFL Object from an **OCFL Repository** using `repo.purgeObject(id)`.

---

## Overview

In digital preservation, objects are generally immutable and append-only. However, when an object is created erroneously or must be deleted for legal/compliance reasons (e.g. GDPR), `purgeObject` cleanly removes:
1. The object's root Namaste declaration (`0=ocfl_object_1.1`).
2. The root `inventory.json` and its checksum sidecar.
3. All version directories (`v1/`, `v2/`, etc.) and all payload files.
4. Any empty parent directory hierarchy routed by the layout extension.

All surrounding objects in the repository remain intact and valid.

```mermaid
graph TD
    subgraph "Before Purge"
        SR1["Storage Root"]
        ObjA["Object A: item-001<br/>(Valid OCFL Object)"]
        ObjB["Object B: item-to-delete<br/>(Target for Purge)"]
        ObjC["Object C: item-003<br/>(Valid OCFL Object)"]
        SR1 --> ObjA
        SR1 --> ObjB
        SR1 --> ObjC
    end

    subgraph "purgeObject('item-to-delete')"
        Action["Delete folder hierarchy, inventories & payload files"]
    end

    subgraph "After Purge"
        SR2["Storage Root"]
        ObjA2["Object A: item-001<br/>(Untouched)"]
        ObjC2["Object C: item-003<br/>(Untouched)"]
        SR2 --> ObjA2
        SR2 --> ObjC2
    end

    ObjB --> Action
    Action --> SR2
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as RepositoryPurgeExample
    participant Repo as OcflRepository
    participant Lock as ObjectLock
    participant FS as Storage Root FS

    Dev->>Ex: run -path ./my-repository -id disposable-item-001
    Ex->>Repo: containsObject("disposable-item-001")
    Repo-->>Ex: true
    Ex->>Repo: purgeObject("disposable-item-001")
    Repo->>Lock: lock("disposable-item-001")
    Repo->>FS: recursively delete object directory & clean empty parents
    FS-->>Repo: Deleted
    Repo->>Lock: unlock("disposable-item-001")
    Repo-->>Ex: Purged successfully
    Ex->>Repo: containsObject("disposable-item-001")
    Repo-->>Ex: false
    Ex->>Dev: Print confirmation
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.repository;

import org.objectspace.gocfl.ocfl.repository.OcflRepository;

import java.nio.file.Path;

public class RepositoryPurgeExample {

    public static void main(String[] args) throws Exception {
        Path repoPath = Path.of("./my-repository");
        String objectId = "disposable-item-001";

        try (OcflRepository repository = OcflRepository.of(repoPath)) {
            // Check existence
            if (repository.containsObject(objectId)) {
                System.out.println("Purging object: " + objectId);
                repository.purgeObject(objectId);
                System.out.println("Object successfully purged.");
            }

            // Confirm removal
            boolean exists = repository.containsObject(objectId);
            System.out.println("Object still present: " + exists);
        }
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryPurgeExample" `
    -Dexec.args="-path ./my-repository -id disposable-item-001"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root directory. |
| `-id <object_id>` | `disposable-item-001` | Unique OCFL Object Identifier to purge. |
