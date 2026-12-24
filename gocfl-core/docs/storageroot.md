# OCFL Storage Root (`org.objectspace.gocfl.ocfl.storageroot`)

The `org.objectspace.gocfl.ocfl.storageroot` package provides modern, type-safe abstractions and implementations for managing top-level **Oxford Common File Layout (OCFL) Storage Roots**.

---

## 1. Architecture Overview

A storage root is the root directory in an OCFL storage hierarchy. It encapsulates root conformance declarations (e.g. `0=ocfl_1.1`), layout configurations (`ocfl_layout.json`), active storage extensions, and recursive discovery of OCFL objects.

```mermaid
classDiagram
    class StorageRoot {
        <<interface>>
        +isWriteable() boolean
        +getLoader() StorageRootLoader
        +getInitializer() StorageRootInitializer
        +withReadFS(fs) StorageRoot
        +withWriteFS(fs) StorageRoot
        +withExtensionManager(manager) StorageRoot
        +getObjectFolders() List~String~
        +objectExists(id) boolean
        +idToFolder(id) String
        +check() void
        +stat(writer, path, id, statInfo) void
    }

    class AbstractStorageRoot {
        <<abstract>>
        #ReadOnlyFileSystem sourceFS
        #WritableFileSystem appendFS
        #ExtensionManager extensionManager
        #OcflVersion version
        #DigestAlgorithm digest
    }

    class StorageRootV10 {
        +StorageRootV10()
    }

    class StorageRootV11 {
        +StorageRootV11()
    }

    class StorageRootV20 {
        +StorageRootV20()
    }

    class StorageRootFactory {
        <<interface>>
        +getVersion() OcflVersion
        +newStorageRoot() StorageRoot
        +newStorageRootLoader() StorageRootLoader
        +newStorageRootInitializer() StorageRootInitializer
        +forVersion(version)$ StorageRootFactory
    }

    StorageRoot <|.. AbstractStorageRoot
    AbstractStorageRoot <|-- StorageRootV10
    AbstractStorageRoot <|-- StorageRootV11
    AbstractStorageRoot <|-- StorageRootV20
    StorageRootFactory ..> StorageRoot : creates
```

---

## 2. Storage Root Lifecycle & Discovery Flow

```mermaid
sequenceDiagram
    autonumber
    participant App as Application
    participant SR as StorageRoot
    participant Init as StorageRootInitializer
    participant ExtMgr as ExtensionManager
    participant FS as WritableFileSystem

    App->>SR: StorageRoot.create().withWriteFS(fs)
    App->>Init: sr.getInitializer().init()
    Init->>FS: writeString("0=ocfl_1.1", "ocfl_1.1\n")
    Init->>ExtMgr: writeConfig(extensionsFS)
    Init->>ExtMgr: storeRootLayout(fs)
    Init->>FS: writeString("ocfl_spec_1.1.md", spec)

    App->>SR: sr.getObjectFolders()
    SR->>FS: listEntries(".") / recursive scan
    FS-->>SR: object directories containing 0=ocfl_object_1.x
    SR-->>App: List of object folder paths
```

---

## 3. Usage Examples

### A. Initializing a Storage Root
```java
WritableFileSystem fs = FileSystemUtils.openLocal(Path.of("/var/ocfl-storage"));
StorageRoot storageRoot = StorageRoot.forVersion(OcflVersion.V1_1)
        .withWriteFS(fs)
        .withExtensionManager(new GocflExtensionManager());

// Bootstrap root conformance, layout and extensions
storageRoot.getInitializer().init();
```

### B. Discovering Objects and Checking Existence
```java
StorageRoot storageRoot = StorageRoot.create()
        .withReadFS(FileSystemUtils.openLocalReadOnly(Path.of("/var/ocfl-storage")));

storageRoot.getLoader().load();

// Scan storage root for all OCFL object directory paths
List<String> objectFolders = storageRoot.getObjectFolders();

// Resolve object ID to storage directory using layout extension
String path = storageRoot.idToFolder("ark:/12345/bcd987");
boolean exists = storageRoot.objectExists("ark:/12345/bcd987");
```
