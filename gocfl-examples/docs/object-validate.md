# Object Validation Example (`ObjectValidateExample`)

Demonstrates validating an **OCFL Object** against the official OCFL Specification rules and validation codes.

---

## Overview

Validates:
- **Namaste File**: Conformance declaration (`0=ocfl_object_1.1`).
- **Inventory & Sidecar**: JSON schema syntax, digest algorithm, sidecar checksum matching.
- **Manifest Integrity**: Physical file presence on disk matching every manifest hash.
- **Version Sequence**: Continuous numbering (`v1`, `v2`, ...), timestamp formatting, and fixity block consistency.

```mermaid
graph TD
    subgraph "Validation Pipeline"
        V_Namaste["1. Namaste Marker Validation (E001/E003)"]
        V_Sidecar["2. Sidecar Checksum Verification (E058/E060)"]
        V_Schema["3. inventory.json Syntax & Version Chains (E033/E040)"]
        V_Manifest["4. Digest Calculation on Payload Files (E066/E092)"]
    end

    subgraph "Validation Output"
        Report["ValidationStatus<br/>(isValid, Errors, Warnings)"]
    end

    V_Namaste --> V_Sidecar --> V_Schema --> V_Manifest --> Report
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as ObjectValidateExample
    participant Core as Ocfl
    participant Val as Validator
    participant Obj as OcflObject

    Dev->>Ex: run -path ./my-storage-root -id my-object-1
    Ex->>Core: validateObject(objectPath)
    Core->>Val: validateObject(objectPath)
    Val->>Obj: verify Namaste marker
    Val->>Obj: verify sidecar & inventory.json
    Val->>Obj: verify payload digests against manifest
    Val-->>Core: ValidationStatus (0 errors, warnings)
    Core-->>Ex: ValidationStatus
    Ex->>Dev: Print report (VALID)
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.object;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.nio.file.Path;

public class ObjectValidateExample {

    public static void main(String[] args) throws Exception {
        Path storageRootPath = Path.of("./my-storage-root");
        String objectId = "my-object-1";

        StorageRoot storageRoot = Ocfl.loadStorageRoot(storageRootPath);
        Path objectPath = storageRootPath.resolve(storageRoot.idToFolder(objectId));

        // Validate OCFL Object
        ValidationStatus status = Ocfl.validateObject(objectPath);

        if (status.isValid()) {
            System.out.println("Object is VALID (Errors: 0, Warnings: " + status.getWarnings().size() + ")");
        } else {
            System.out.println("Object is INVALID (Errors: " + status.getErrors().size() + ")");
            status.getErrors().forEach(err -> System.err.println("  - " + err.getMessage()));
        }
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectValidateExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root. |
| `-id <object_id>` | `my-object-id` | Identifier of the OCFL object to validate. |
| `-objectpath <path>` | *(Optional)* | Direct path to the object directory. |
