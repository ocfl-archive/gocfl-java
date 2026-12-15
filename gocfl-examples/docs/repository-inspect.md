# Repository Inspect & Validate Example (`RepositoryInspectExample`)

Demonstrates exploring object inventories, version histories, file manifests, and specification validation reports in an **OCFL Repository**.

---

## Overview

`OcflRepository` exposes structured metadata models and validation utilities to inspect repository state:
- **`listObjectIds()` / `streamObjectIds()`**: Scans and returns all object IDs currently stored.
- **`describeObject(id)`**: Returns an `ObjectDetails` record with:
  - `headVersion()` & `ocflVersion()`
  - `digestAlgorithm()`
  - `versions()`: Chronological list of `VersionDetail` records (version number, committer name/email, message, creation timestamp).
  - `files()`: Map of all active logical paths to their SHA-512 hashes.
- **`validateObject(id)`**: Runs full spec compliance validation against Namaste, sidecars, and digest manifests.
- **`validateRepository()`**: Validates storage root layout and conformance.

```mermaid
classDiagram
    class OcflRepository {
        +listObjectIds() List~String~
        +describeObject(String id) ObjectDetails
        +validateObject(String id) ValidationStatus
        +validateRepository() ValidationStatus
    }

    class ObjectDetails {
        +String objectId
        +OcflVersion ocflVersion
        +VersionNumber headVersion
        +DigestAlgorithm digestAlgorithm
        +List~VersionDetail~ versions
        +Map~String, String~ files
        +hasFile(String path) boolean
        +getDigest(String path) String
        +getFileCount() int
        +getVersionCount() int
    }

    class VersionDetail {
        +VersionNumber versionNumber
        +OffsetDateTime created
        +String message
        +String userName
        +String userAddress
    }

    class ValidationStatus {
        +boolean isValid()
        +List~ValidationError~ getErrors()
        +List~ValidationWarning~ getWarnings()
    }

    OcflRepository --> ObjectDetails : describes
    ObjectDetails *-- VersionDetail : contains
    OcflRepository --> ValidationStatus : validates
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as RepositoryInspectExample
    participant Repo as OcflRepository
    participant Inv as Inventory Reader
    participant Val as Spec Validator

    Dev->>Ex: run -path ./my-repository -id item-001
    Ex->>Repo: listObjectIds()
    Repo-->>Ex: ["item-001", "item-002", ...]
    Ex->>Repo: describeObject("item-001")
    Repo->>Inv: load inventory.json
    Inv-->>Repo: ObjectDetails
    Repo-->>Ex: ObjectDetails (versions, manifests)
    Ex->>Repo: validateObject("item-001")
    Repo->>Val: verify Namaste, digests & sidecars
    Val-->>Repo: ValidationStatus (isValid: true)
    Repo-->>Ex: ValidationStatus
    Ex->>Dev: Print version timeline, active files & validation report
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.repository;

import org.objectspace.gocfl.ocfl.repository.ObjectDetails;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.nio.file.Path;
import java.util.List;

public class RepositoryInspectExample {

    public static void main(String[] args) throws Exception {
        Path repoPath = Path.of("./my-repository");

        try (OcflRepository repository = OcflRepository.of(repoPath)) {
            // 1. List all object IDs
            List<String> objectIds = repository.listObjectIds();
            System.out.println("Stored Objects: " + objectIds);

            for (String id : objectIds) {
                // 2. Describe object details
                ObjectDetails details = repository.describeObject(id);
                System.out.println("\nObject: " + id);
                System.out.println("  Head Version: " + details.headVersion());
                System.out.println("  Total Files : " + details.getFileCount());

                System.out.println("  Version History:");
                for (ObjectDetails.VersionDetail v : details.versions()) {
                    System.out.println("    [" + v.versionNumber() + "] " + v.message() + " (by " + v.userName() + ")");
                }

                // 3. Validate object
                ValidationStatus status = repository.validateObject(id);
                System.out.println("  Is Valid    : " + status.isValid());
            }

            // 4. Validate repository storage root
            ValidationStatus repoStatus = repository.validateRepository();
            System.out.println("\nRepository Conformance Valid: " + repoStatus.isValid());
        }
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryInspectExample" `
    -Dexec.args="-path ./my-repository"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root directory. |
| `-id <object_id>` | *(Optional)* | Inspect only the specified object ID (otherwise inspects all objects). |
