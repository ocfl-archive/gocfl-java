# OCFL Object (`org.objectspace.gocfl.ocfl.object`)

The `org.objectspace.gocfl.ocfl.object` package coordinates the high-level orchestration of **Oxford Common File Layout (OCFL) Objects**: initializing, mutating and committing versions (`VersionWriter`), loading (`Loader`), extracting (`Extractor`), and validating (`Validator`).

---

## 1. Architecture Overview

```mermaid
classDiagram
    class OcflObject {
        <<interface>>
        +getExtractor() Extractor
        +getInitializer() Initializer
        +getLoader() Loader
        +getValidator() Validator
        +startUpdate(message, user, address, echo) VersionWriter
        +getInventory() Inventory
        +withReadFS(fs) OcflObject
        +withWriteFS(fs) OcflObject
        +getId() String
        +getDigestAlgorithm() DigestAlgorithm
        +getOcflVersion() OcflVersion
        +stat(writer, statInfo) void
    }

    class AbstractOcflObject {
        <<abstract>>
        #ReadOnlyFileSystem readFS
        #WritableFileSystem writeFS
        #Inventory inventory
        #ExtensionManager extensionManager
        #OcflVersion version
        #ObjectFactory factory
    }

    class OcflObjectV10 {
        +OcflObjectV10()
    }

    class OcflObjectV11 {
        +OcflObjectV11()
    }

    class OcflObjectV20 {
        +OcflObjectV20()
    }

    class VersionWriter {
        <<interface>>
        +init(message, name, address) void
        +addFile(sourceFS, path, checkDuplicate, area, noHook, isDir) void
        +addData(data, path, checkDuplicate, area, noHook, isDir) void
        +addReader(input, files, area, noHook, isDir) String
        +deleteFile(virtualFilename, digest) void
        +renameFile(src, dest, digest) void
        +close() void
    }

    class Validator {
        <<interface>>
        +validate() void
    }

    class Extractor {
        <<interface>>
        +extract(version, withManifest, area) void
        +getFileReader(name) InputStream
        +getMetadata() Metadata
    }

    OcflObject <|.. AbstractOcflObject
    AbstractOcflObject <|-- OcflObjectV10
    AbstractOcflObject <|-- OcflObjectV11
    AbstractOcflObject <|-- OcflObjectV20

    OcflObject ..> VersionWriter : creates
    OcflObject ..> Validator : creates
    OcflObject ..> Extractor : creates
```

---

## 2. Version Commit & Multi-Hash Streaming Flow

When adding files to an OCFL version, `DefaultVersionWriter` leverages `gocfl-utils`'s `ChecksumOutputStream` to stream data directly into the content directory while concurrently computing primary digests (SHA-512) and auxiliary fixities (MD5, SHA-1):

```mermaid
sequenceDiagram
    autonumber
    participant App as Application
    participant VW as VersionWriter
    participant CS as ChecksumOutputStream (gocfl-utils)
    participant FS as WritableFileSystem
    participant Inv as Inventory

    App->>VW: addData(bytes, "data/file.txt")
    VW->>CS: new ChecksumOutputStream([SHA512, MD5], fileOut)
    VW->>CS: transferTo(checksumOut)
    CS->>FS: write binary stream to "v1/content/data/file.txt"
    CS-->>VW: computed digests: {SHA512: "a1b2...", MD5: "c3d4..."}
    VW->>Inv: manifest.addFile("v1/content/data/file.txt", "a1b2...")
    VW->>Inv: version.state.addFile("data/file.txt", "a1b2...")
    VW->>Inv: fixity.addFile("v1/content/data/file.txt", MD5, "c3d4...")

    App->>VW: close()
    VW->>FS: write "v1/inventory.json" & sidecar
    VW->>FS: write "inventory.json" & sidecar
```

---

## 3. Usage Examples

### A. Creating an Object and Writing Versions
```java
WritableFileSystem fs = FileSystemUtils.openLocal(Path.of("/var/ocfl-storage/obj1"));
OcflObject obj = OcflObject.forVersion(OcflVersion.V1_1).withWriteFS(fs);

// Bootstrap object root
obj.getInitializer().init("urn:example:obj1", DigestAlgorithm.SHA512, List.of(DigestAlgorithm.MD5));

// Commit Version 1
try (VersionWriter vw1 = obj.startUpdate("Initial deposit", "Alice", "alice@example.org", false)) {
    vw1.addData("Hello OCFL\n".getBytes(StandardCharsets.UTF_8), "notes.txt", true, "", false, false);
}

// Commit Version 2 (Modify state)
try (VersionWriter vw2 = obj.startUpdate("Rename and add", "Bob", "bob@example.org", false)) {
    vw2.renameFile("notes.txt", "README.txt", null);
    vw2.addData("Extra data\n".getBytes(StandardCharsets.UTF_8), "data/records.csv", true, "", false, false);
}
```

### B. Extracting and Reading Content
```java
OcflObject obj = OcflObject.create().withReadFS(FileSystemUtils.openLocalReadOnly(Path.of("/var/ocfl-storage/obj1")));
obj.getLoader().load();

// Read latest file stream directly
try (InputStream in = obj.getExtractor().getFileReader("README.txt")) {
    String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
}

// Extract complete version 1 snapshot into target folder
WritableFileSystem exportFS = FileSystemUtils.openLocal(Path.of("/tmp/export"));
obj.getExtractor().withDestFS(exportFS).extract(VersionNumber.V1, false, "");
```

### C. Validating an Object
```java
OcflObject obj = OcflObject.create().withReadFS(FileSystemUtils.openLocalReadOnly(Path.of("/var/ocfl-storage/obj1")));
obj.getLoader().load();

Validator validator = obj.getValidator();
validator.validate(); // Verifies Namaste, version folder sequence, manifest consistency, and fixity digests
```
