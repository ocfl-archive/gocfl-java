# Repository Update Object Example (`RepositoryUpdateExample`)

Demonstrates granular, staged mutations on an OCFL Object in an **OCFL Repository** using `repo.updateObject(...)` and the `ObjectUpdater` fluent builder.

---

## Overview

Unlike `putObject` which synchronizes an entire directory snapshot, `updateObject` allows fine-grained, transactional changes within a new version. Using the `ObjectUpdater` callback, you can:
- **Add or overwrite files** from `String`, byte array (`byte[]`), local `Path`, or `InputStream`.
- **Rename or move files** in the logical state (`renameFile(src, dst)`).
- **Remove files** from the current version (`removeFile(path)`).
- **Compute auxiliary fixity digests** (e.g. `MD5`, `SHA-1`, `BLAKE2b`).

```mermaid
graph TD
    subgraph "Object State: Version 1 (v1)"
        V1_F1["README.md"]
        V1_F2["data/records.csv"]
    end

    subgraph "updateObject (ObjectUpdater Mutations)"
        Mut1["updater.addData('...', 'metadata/status.json')"]
        Mut2["updater.addStream(in, 'reports/summary.txt')"]
        Mut3["updater.renameFile('README.md', 'docs/README.txt')"]
        Mut4["updater.removeFile('data/records.csv')"]
        Mut5["updater.withFixity(MD5, SHA1)"]
    end

    subgraph "Object State: Version 2 (v2)"
        V2_F1["docs/README.txt (Renamed from v1, content deduplicated)"]
        V2_F2["metadata/status.json (New payload in v2/content)"]
        V2_F3["reports/summary.txt (New payload in v2/content)"]
    end

    V1_F1 --> Mut3
    V1_F2 --> Mut4
    Mut1 --> V2_F2
    Mut2 --> V2_F3
    Mut3 --> V2_F1
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as RepositoryUpdateExample
    participant Repo as OcflRepository
    participant Lock as ObjectLock
    participant Upd as ObjectUpdater
    participant Inv as Inventory Writer

    Dev->>Ex: run -path ./my-repository -id item-001
    Ex->>Repo: updateObject("item-001", versionInfo, updater -> {...})
    Repo->>Lock: lock("item-001")
    Repo->>Upd: create staged builder
    Ex->>Upd: addData("...", "metadata/status.json")
    Ex->>Upd: addStream(in, "reports/summary.txt")
    Ex->>Upd: renameFile("README.md", "docs/README.txt")
    Ex->>Upd: removeFile("data/records.csv")
    Ex->>Upd: withFixity(MD5, SHA1)
    Upd->>Inv: commit new version (v2) with updated state map & fixities
    Repo->>Lock: unlock("item-001")
    Repo-->>Ex: Version 2 committed
    Ex->>Repo: describeObject("item-001")
    Repo-->>Ex: ObjectDetails (headVersion: v2)
    Ex->>Dev: Print active files & digests
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.repository;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.repository.ObjectDetails;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class RepositoryUpdateExample {

    public static void main(String[] args) throws Exception {
        Path repoPath = Path.of("./my-repository");
        String objectId = "item-001";

        try (OcflRepository repository = OcflRepository.of(repoPath)) {
            VersionInfo versionInfo = VersionInfo.of(
                    "Update documentation and add summary report",
                    "Curator Bob",
                    "mailto:bob@example.org"
            );

            repository.updateObject(objectId, versionInfo, updater -> {
                // 1. Add text file
                updater.addData("{\"status\":\"published\",\"revised\":true}", "metadata/status.json");

                // 2. Stream binary data
                byte[] reportBytes = "Executive Summary\nAll checks passed.\n".getBytes(StandardCharsets.UTF_8);
                updater.addStream(new ByteArrayInputStream(reportBytes), "reports/summary.txt");

                // 3. Rename existing file
                updater.renameFile("README.md", "docs/README.txt");

                // 4. Remove obsolete file
                updater.removeFile("data/records.csv");

                // 5. Add auxiliary fixity algorithms
                updater.withFixity(DigestAlgorithm.MD5, DigestAlgorithm.SHA1);
            });

            ObjectDetails details = repository.describeObject(objectId);
            System.out.println("New Head Version: " + details.headVersion());
            details.files().forEach((path, hash) ->
                    System.out.println("  - " + path + " (" + hash + ")"));
        }
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryUpdateExample" `
    -Dexec.args="-path ./my-repository -id item-001"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root directory. |
| `-id <object_id>` | `item-001` | Unique OCFL Object Identifier. |
| `-message <msg>` | `Apply updates...` | Commit message describing the changes. |
| `-user <name>` | `Curator Bob` | Name of the committer. |
| `-address <uri>` | `mailto:bob@example.org` | Contact address/URI of the committer. |
