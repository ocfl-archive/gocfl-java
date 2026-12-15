# Repository Full Lifecycle Example (`RepositoryLifecycleExample`)

Demonstrates an end-to-end, all-in-one developer walkthrough of the **OCFL Repository** lifecycle.

---

## Overview

This example walks through every major stage of managing digital preservation objects within an OCFL repository:
1. **Repository Setup**: Initializing the storage root and locking subsystem.
2. **Object Ingest (v1)**: Depositing an initial directory payload.
3. **Version Evolution (v2)**: Staging file additions, renames, deletions, and auxiliary fixities.
4. **Data Retrieval**: Reading logical files across versions.
5. **Metadata Inspection**: Viewing version chronologies and SHA-512 manifest digests.
6. **Conformance Validation**: Checking object and storage root integrity.
7. **Payload Export**: Extracting version files to disk.
8. **Object Purge**: Cleanly deleting the object and confirming repository state.

```mermaid
stateDiagram-v2
    [*] --> Uninitialized
    Uninitialized --> Initialized : Ocfl.createRepository(...)
    Initialized --> Version1_Committed : repo.putObject(id, v1Source, v1Info)
    Version1_Committed --> Version2_Committed : repo.updateObject(id, v2Info, updater)
    Version2_Committed --> Content_Read : repo.readString(...) / repo.readFile(...)
    Content_Read --> Validated : repo.validateObject(id) & repo.validateRepository()
    Validated --> Exported : repo.getObject(id, destPath)
    Exported --> Purged : repo.purgeObject(id)
    Purged --> [*]
```

---

## Architecture and Flowchart

```mermaid
graph TD
    subgraph "1. Initialization"
        Init["Ocfl.createRepository(path, V1_1, SHA512)"]
    end

    subgraph "2. Initial Ingest (v1)"
        Put["repo.putObject(id, v1Source, v1Info)"]
    end

    subgraph "3. Mutations (v2)"
        Upd["repo.updateObject(id, v2Info, updater -> {<br/>  updater.addData('docs/README.md')<br/>  updater.renameFile('README.md', 'docs/README.old.md')<br/>  updater.removeFile('data/records.csv')<br/>  updater.withFixity(MD5, SHA1)<br/>})"]
    end

    subgraph "4. Access & Validation"
        Read["repo.readString(id, v2, 'docs/README.md')"]
        Val["repo.validateObject(id)<br/>repo.validateRepository()"]
    end

    subgraph "5. Extraction & Cleanup"
        Export["repo.getObject(id, extractDir)"]
        Purge["repo.purgeObject(id)"]
    end

    Init --> Put
    Put --> Upd
    Upd --> Read
    Read --> Val
    Val --> Export
    Export --> Purge
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as RepositoryLifecycleExample
    participant Repo as OcflRepository
    participant SR as StorageRoot
    participant Obj as OcflObject

    Dev->>Ex: run -path ./my-repository -id lifecycle-item-01
    Ex->>Repo: Ocfl.createRepository(...)
    Repo->>SR: initStorageRoot(0=ocfl_1.1)
    Ex->>Repo: putObject("lifecycle-item-01", v1Source, v1Info)
    Repo->>Obj: commit version 1
    Ex->>Repo: updateObject("lifecycle-item-01", v2Info, updater)
    Repo->>Obj: commit version 2 (mutations + fixity)
    Ex->>Repo: readString("lifecycle-item-01", v2, "docs/README.md")
    Repo-->>Ex: "Updated content..."
    Ex->>Repo: validateObject("lifecycle-item-01")
    Repo-->>Ex: VALID
    Ex->>Repo: getObject("lifecycle-item-01", extractPath)
    Repo-->>Ex: Files written to disk
    Ex->>Repo: purgeObject("lifecycle-item-01")
    Repo-->>Ex: Object purged
    Ex->>Dev: Print complete lifecycle report
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.repository;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.repository.ObjectDetails;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.file.Files;
import java.nio.file.Path;

public class RepositoryLifecycleExample {

    public static void main(String[] args) throws Exception {
        Path repoPath = Path.of("./my-repository");
        String objectId = "lifecycle-demo-001";

        // 1. Initialize Repository
        try (OcflRepository repository = Ocfl.createRepository(repoPath, OcflVersion.V1_1, DigestAlgorithm.SHA512)) {

            // 2. Ingest Directory (v1)
            Path v1Source = Files.createTempDirectory("v1-src-");
            Files.writeString(v1Source.resolve("README.md"), "# Initial Readme");
            Files.writeString(v1Source.resolve("data.csv"), "id,val\n1,100\n");
            repository.putObject(objectId, v1Source, VersionInfo.of("Version 1 initial deposit"));

            // 3. Staged Mutations (v2)
            repository.updateObject(objectId, VersionInfo.of("Version 2 updates"), updater -> {
                updater.addData("# Revised Readme in v2", "docs/README.md");
                updater.renameFile("README.md", "docs/README.old.md");
                updater.removeFile("data.csv");
                updater.withFixity(DigestAlgorithm.MD5, DigestAlgorithm.SHA1);
            });

            // 4. Read File Content
            String readmeV2 = repository.readString(objectId, VersionNumber.from("v2"), "docs/README.md");
            System.out.println("v2 README: " + readmeV2);

            // 5. Inspect Object Details
            ObjectDetails details = repository.describeObject(objectId);
            System.out.println("Head Version: " + details.headVersion());

            // 6. Validate Conformance
            ValidationStatus objVal = repository.validateObject(objectId);
            System.out.println("Object Valid: " + objVal.isValid());

            // 7. Extract Version Files
            Path extractDest = Files.createTempDirectory("extracted-");
            repository.getObject(objectId, extractDest);

            // 8. Purge Object
            repository.purgeObject(objectId);
            System.out.println("Contains after purge: " + repository.containsObject(objectId));
        }
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryLifecycleExample" `
    -Dexec.args="-path ./my-repository -id lifecycle-demo-001"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root directory. |
| `-id <object_id>` | `lifecycle-demo-001` | Unique OCFL Object Identifier. |
