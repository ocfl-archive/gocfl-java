# gocfl-examples

Runnable examples, quickstarts, and integration walkthroughs for **gocfl-java** using modern Java 21+.

---

## Overview

This module provides standalone, executable Java programs demonstrating common OCFL operations corresponding to the `gocfl` Go examples:

```mermaid
graph LR
    SR["1. StorageRootInitExample<br/>(Initialize Storage Root)"] --> OA["2. ObjectAddExample<br/>(Create Object & v1)"]
    OA --> OU["3. ObjectUpdateExample<br/>(Mutate Files & v2)"]
    OU --> OV["4. ObjectValidateExample<br/>(Validate Spec Compliance)"]
    OU --> OE["5. ObjectExtractExample<br/>(Extract Version Content)"]
    OU --> OM["6. ObjectMetadataExample<br/>(Inspect Inventory & Hashes)"]
    
    subgraph "All-In-One"
        FC["FullLifecycleCreateExample<br/>(StorageRoot + Object + v1 + Validation)"]
    end
```

---

## Available Examples

| Example Class | Corresponds to Go | Description |
|---|---|---|
| **`StorageRootInitExample`** | `storageroot_init` | Initializes a new OCFL Storage Root directory (`0=ocfl_1.1`). |
| **`ObjectAddExample`** | `object_add` | Bootstraps a new OCFL Object and commits initial files in Version 1 (`v1`). |
| **`ObjectUpdateExample`** | `object_upd` | Updates an existing object with file renames, deletions, and new files in Version 2 (`v2`). |
| **`ObjectValidateExample`** | `object_validate` | Validates an OCFL Object against the OCFL Specification (Namaste, digests, sidecars). |
| **`ObjectExtractExample`** | `object_extract` | Extracts files from an OCFL Object version into a destination directory. |
| **`ObjectMetadataExample`** | `object_metadata` | Reads and formats structural and cryptographic metadata from `inventory.json`. |
| **`FullLifecycleCreateExample`** | `create` | Complete end-to-end lifecycle walkthrough from storage root initialization to object validation. |

---

## How to Run

### 1. In Your IDE (IntelliJ IDEA / Eclipse)
Right-click on any example class (or click the green **Run** icon next to `public static void main`) and select **Run '...main()'**.

---

### 2. Using Maven Wrapper (`mvnw`)

Execute any example directly from the command line using the `exec-maven-plugin`:

```powershell
# 1. Initialize a Storage Root
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.storageroot.StorageRootInitExample" `
    -Dexec.args="-path ./my-storage-root"

# 2. Create an Object and Commit Version 1
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectAddExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"

# 3. Update the Object to Version 2
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectUpdateExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"

# 4. Validate the Object
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectValidateExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"

# 5. Extract Object Files
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectExtractExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1 -dest ./extracted-files"

# 6. Display Object Metadata
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectMetadataExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"

# 7. Run Full Lifecycle Creation
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.create.FullLifecycleCreateExample" `
    -Dexec.args="-path ./my-storage-root -id demo-obj"
```

---

## Command Line Parameters

All examples support standard CLI parameters:

- **`-path <path>`**: Absolute or relative path to the OCFL Storage Root.
- **`-id <object_id>`**: *(Optional)* The OCFL Object ID (defaults to `my-object-id`).
- **`-objectpath <path>`**: *(Alternative)* Direct path to an OCFL Object directory (bypasses storage root folder routing).
- **`-dest <path>`**: *(For extraction)* Destination directory where files will be extracted.
- **`-version <vX>`**: *(For extraction)* Specific version number to extract (e.g. `v1`, defaults to head version).

---

## Code Walkthroughs

Detailed explanations and code snippets are available in [**docs/examples.md**](docs/examples.md).
