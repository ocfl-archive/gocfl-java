# OCFL Examples Guide

This guide provides detailed explanations and code walkthroughs for running OCFL operations in **gocfl-java** (Java 21+).

---

## Architecture and Execution Flow

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant SR as StorageRootInitExample
    participant OA as ObjectAddExample
    participant OU as ObjectUpdateExample
    participant OV as ObjectValidateExample
    participant OE as ObjectExtractExample
    participant OM as ObjectMetadataExample
    participant Core as gocfl-core (Ocfl Facade)

    Note over Dev,Core: 1. Storage Root Initialization
    Dev->>SR: run -path ./storage-root
    SR->>Core: Ocfl.initStorageRoot(path, V1_1, SHA512)
    Core-->>SR: StorageRoot (0=ocfl_1.1)

    Note over Dev,Core: 2. Object Creation & Version 1
    Dev->>OA: run -path ./storage-root -id obj-1
    OA->>Core: Ocfl.initObject(objPath, "obj-1", V1_1, SHA512)
    OA->>Core: writer.addData(...)
    Core-->>OA: Version 1 committed (v1/content/..., inventory.json)

    Note over Dev,Core: 3. Version Update & Mutations (v2)
    Dev->>OU: run -path ./storage-root -id obj-1
    OU->>Core: Ocfl.loadObject(objPath)
    OU->>Core: writer.renameFile("file1.txt", "README.txt")
    OU->>Core: writer.deleteFile("docs/note.md")
    OU->>Core: writer.addData(...)
    Core-->>OU: Version 2 committed (v2/content/..., updated inventory)

    Note over Dev,Core: 4. Validation, Extraction & Metadata
    Dev->>OV: run -path ./storage-root -id obj-1
    OV->>Core: Ocfl.validateObject(objPath)
    Core-->>OV: ValidationStatus (is valid: true)

    Dev->>OE: run -path ./storage-root -id obj-1 -dest ./output
    OE->>Core: Ocfl.extract(objPath, destPath, LATEST)
    Core-->>OE: Files written to ./output

    Dev->>OM: run -path ./storage-root -id obj-1
    OM->>Core: Ocfl.extractMetadata(objPath)
    Core-->>OM: Metadata record
```

---

## 1. Storage Root Initialization (`StorageRootInitExample`)

### Purpose
Initializes a new OCFL Storage Root directory, placing the Namaste conformance file (`0=ocfl_1.1`) and the default layout extension config.

### Java Implementation
```java
Path storageRootPath = Path.of("./my-storage-root");

StorageRoot storageRoot = Ocfl.initStorageRoot(
    storageRootPath,
    OcflVersion.V1_1,
    DigestAlgorithm.SHA512
);
```

### Command
```powershell
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.storageroot.StorageRootInitExample" `
    -Dexec.args="-path ./my-storage-root"
```

---

## 2. Object Creation and Version 1 (`ObjectAddExample`)

### Purpose
Initializes an OCFL Object folder, creates the root Namaste declaration (`0=ocfl_object_1.1`), and writes the initial payload files into `v1/content/` with SHA-512 hashes.

### Java Implementation
```java
Path objectPath = storageRootPath.resolve(storageRoot.idToFolder("my-object-1"));

// Initialize object structure
OcflObject obj = Ocfl.initObject(objectPath, "my-object-1", OcflVersion.V1_1, DigestAlgorithm.SHA512);

// Add initial files via try-with-resources
try (VersionWriter writer = obj.startUpdate(
    "Initial version with three files",
    "GOCFL Admin",
    "mailto:admin@example.org",
    false
)) {
    writer.addData("Hello OCFL".getBytes(StandardCharsets.UTF_8), "file1.txt", true, "", false, false);
    writer.addData("# Docs".getBytes(StandardCharsets.UTF_8), "docs/note.md", true, "", false, false);
    writer.addData("{\"status\": \"active\"}".getBytes(StandardCharsets.UTF_8), "config.json", true, "", false, false);
}
```

### Command
```powershell
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectAddExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"
```

---

## 3. Adding and Updating Content (`ObjectUpdateExample`)

### Purpose
Demonstrates state mutation across versions: renaming files, deleting files, updating existing files, and adding new content.

### Java Implementation
```java
OcflObject obj = Ocfl.loadObject(objectPath);

try (VersionWriter writer = obj.startUpdate(
    "Updating object: renaming, removing, and adding files",
    "GOCFL Admin",
    "mailto:admin@example.org",
    false
)) {
    // Rename existing file
    writer.renameFile("file1.txt", "README.txt", null);

    // Delete existing file
    writer.deleteFile("docs/note.md", null);

    // Add new files
    writer.addData("Summary text".getBytes(StandardCharsets.UTF_8), "notes/summary.txt", true, "", false, false);
    writer.addData("{\"status\": \"updated\"}".getBytes(StandardCharsets.UTF_8), "config.json", true, "", false, false);
}
```

### Command
```powershell
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectUpdateExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"
```

---

## 4. Object Validation (`ObjectValidateExample`)

### Purpose
Performs complete specification conformance validation: verifies Namaste files, digest algorithms, inventory sidecar hashes, manifest fixity entries, and version sequence integrity.

### Java Implementation
```java
ValidationStatus status = Ocfl.validateObject(objectPath);

if (status.isValid()) {
    System.out.println("Object is 100% compliant with OCFL!");
} else {
    for (ValidationError error : status.getErrors()) {
        System.err.println("Error [" + error.getCode() + "]: " + error.getMessage());
    }
}
```

### Command
```powershell
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectValidateExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"
```

---

## 5. Extracting Objects (`ObjectExtractExample`)

### Purpose
Extracts all files in the head version (or a specific version) of an OCFL Object to an external destination folder on the filesystem.

### Java Implementation
```java
Path destPath = Path.of("./extracted-files");

// Extract head version (or specify VersionNumber.of("v1"))
Ocfl.extract(objectPath, destPath, VersionNumber.LATEST);
```

### Command
```powershell
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectExtractExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1 -dest ./extracted-files"
```

---

## 6. Inspecting Object Metadata (`ObjectMetadataExample`)

### Purpose
Extracts structural and cryptographic metadata from `inventory.json` including version logs, timestamps, user identities, and logical file mappings.

### Java Implementation
```java
Metadata meta = Ocfl.extractMetadata(objectPath);

System.out.println("Object ID: " + meta.id());
System.out.println("Head Version: " + meta.head());
System.out.println("Files in Head: " + meta.fileMap().size());
```

### Command
```powershell
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.object.ObjectMetadataExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"
```

---

## 7. Full Lifecycle Creation (`FullLifecycleCreateExample`)

### Purpose
An all-in-one runnable demonstration showing the complete progression from Storage Root creation through Object initialization, content writing, and specification validation in a single command.

### Command
```powershell
.\mvnw.cmd -pl gocfl-examples compile exec:java `
    -Dexec.mainClass="org.gocfl.examples.create.FullLifecycleCreateExample" `
    -Dexec.args="-path ./my-storage-root -id demo-obj"
```
