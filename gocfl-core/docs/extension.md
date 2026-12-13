# OCFL Extension Framework Documentation

The `org.gocfl.ocfl.extension` package provides the core interfaces, configuration models, virtual file system abstractions, and management logic for OCFL community and custom extensions, ported from Go's `gocfl/pkg/ocfl/extension` and `gocfl/pkg/extensions`.

---

## Architecture Overview

```mermaid
classDiagram
    class Extension {
        <<interface>>
        +getName() String
        +getConfig() Object
        +load(JsonNode, ExtensionFileSystem)
        +setParams(Map)
        +writeConfig(ExtensionFileSystem)
        +isRegistered() boolean
        +terminate()
        +withLogger(OcflLogger) Extension
        +getLogger() OcflLogger
    }

    class InitialExtension {
        <<interface>>
        +getExtension() String
        +setExtension(String)
    }

    class ExtensionManager {
        <<interface>>
        +getExtensions() List~Extension~
        +add(Extension)
        +finalizeManager()
        +getConfigName(String) Object
        +setInitial(InitialExtension)
        +getInitial() InitialExtension
        +storeRootLayout(ExtensionFileSystem)
        +writeLayout(ExtensionFileSystem)
    }

    class ExtensionFactory {
        <<interface>>
        +registerExtension(String, Supplier, String)
        +addCreator(String, ExtensionCreator, String)
        +loadExtensionFile(ExtensionFileSystem) Extension
        +loadExtensionData(JsonNode, ExtensionFileSystem) Extension
        +loadExtensionManager(ExtensionFileSystem) ExtensionManager
        +withStrictExtensionConfig(boolean) ExtensionFactory
        +getExtensionDocs() Map~String, String~
    }

    class ExtensionFileSystem {
        <<interface>>
        +exists(String) boolean
        +isDirectory(String) boolean
        +listDirectories(String) List~String~
        +listEntries(String) List~String~
        +readString(String) String
        +writeString(String, String)
        +openReader(String) Reader
        +createWriter(String) Writer
        +openInputStream(String) InputStream
        +createOutputStream(String) OutputStream
        +subFileSystem(String) ExtensionFileSystem
    }

    class InitialExtensionImpl {
        +getName() String
        +getExtension() String
    }

    class GocflExtensionManager {
        +add(Extension)
        +finalizeManager()
        +buildStorageRootPath(Object, String) String
        +buildObjectManifestPath(String, String) String
        +buildObjectStatePath(String, String) String
        +buildObjectExtractPath(String, String) String
        +getFixityDigests() List~DigestAlgorithm~
        +getMetadata(ExtensionFileSystem, Object) Map
    }

    class DefaultExtensionFactory {
        +loadExtensionManager(ExtensionFileSystem) ExtensionManager
    }

    Extension <|-- InitialExtension
    Extension <|-- ExtensionManager
    InitialExtension <|.. InitialExtensionImpl
    ExtensionManager <|.. GocflExtensionManager
    ExtensionFactory <|.. DefaultExtensionFactory
    ExtensionManager ..> ExtensionFileSystem : I/O
    ExtensionFactory ..> ExtensionFileSystem : I/O
```

---

## Extension Loading & Lifecycle Workflow

```mermaid
sequenceDiagram
    autonumber
    participant App as Client / Loader
    participant Factory as ExtensionFactory
    participant FS as ExtensionFileSystem
    participant Initial as InitialExtension (initial)
    participant Mgr as GocflExtensionManager
    participant Ext as Managed Extensions

    App->>Factory: loadExtensionManager(fsys)
    Factory->>FS: listEntries(".")
    loop For each sub-directory
        Factory->>FS: readString("config.json")
        Factory->>Factory: loadExtensionData(jsonNode)
    end
    Factory->>Factory: extractInitial() (or fallback to default "initial")
    Factory->>Factory: extractManager() (target: "NNNN-gocfl-extension-manager")
    loop For each other extension
        Factory->>Mgr: add(extension)
    end
    Factory->>Mgr: finalizeManager() (applies sort & exclusion)
    Factory->>Mgr: setInitial(initial)
    Factory-->>App: return configured ExtensionManager
```

---

## Core Components

### 1. `Extension`
The fundamental contract for all OCFL extensions.
- **`getName()`**: Returns the unique extension name (e.g. `initial`, `NNNN-gocfl-extension-manager`).
- **`getConfig()`**: Returns the extension's configuration model or properties map.
- **`load(JsonNode, ExtensionFileSystem)`**: Initializes the extension from configuration data and an optional scoped file system.
- **`setParams(Map<String, String>)`**: Configures CLI / runtime parameters.
- **`writeConfig(ExtensionFileSystem)`**: Persists the extension's `config.json`.
- **`terminate()`**: Performs resource cleanup on shutdown (supports `try-with-resources`).

### 2. `InitialExtension` (`initial`)
Specifies which functional extension must take precedence over all other extensions in an object or storage root.
- Configuration file `initial/config.json`:
  ```json
  {
    "extensionName": "initial",
    "extension": "NNNN-gocfl-extension-manager"
  }
  ```

### 3. `ExtensionManager` & `GocflExtensionManager` (`NNNN-gocfl-extension-manager`)
The orchestrator that collects, manages, sorts, and excludes active extensions across hook groups.
- **Hook Sorting (`sort`)**: Enforces exact execution order within each hook category (e.g. executing `NNNN-direct-clean-path-layout` before `NNNN-content-subpath`).
- **Hook Exclusion (`exclusion`)**: Eliminates conflicting extensions in the same hook category (e.g. keeping only the first active storage layout extension).
- **Layout Persistence (`writeLayout`)**: Automatically outputs `ocfl_layout.json` if one layout is active, or references the extension manager if multiple layouts coordinate.

### 4. Hook Groups

| Hook Interface | Hook Name | Purpose |
|---|---|---|
| `ExtensionStorageRootPath` | `StorageRootPath` | Translates object IDs to directory paths and writes `ocfl_layout.json`. |
| `ExtensionObjectContentPath` | `ObjectContentPath` | Transforms file paths inside object version content directories. |
| `ExtensionObjectStatePath` | `ObjectStatePath` | Transforms logical file paths recorded in version state blocks. |
| `ExtensionObjectExtractPath` | `ObjectExtractPath` | Adjusts relative extraction paths for external tools. |
| `ExtensionContentChange` | `ContentChange` | Lifecycle callbacks before/after adding, updating, or deleting content files. |
| `ExtensionObjectChange` | `ObjectChange` | Lifecycle callbacks before/after updating object versions. |
| `ExtensionFixityDigest` | `FixityDigest` | Supplies additional cryptographic fixity digest algorithms. |
| `ExtensionMetadata` | `Metadata` | Provides technical or domain metadata for reporting. |
| `ExtensionArea` | `Area` | Resolves internal relative paths for dedicated content areas. |
| `ExtensionStream` | `Stream` | Intercepts binary data streams for on-the-fly hashing or indexing. |
| `ExtensionNewVersion` | `Version` | Evaluates if extra preservation/migration versions must be created. |

### 5. `ExtensionFileSystem` (Standard Java NIO.2 Virtual File System)
A fully native Java NIO.2 virtual filesystem interface and wrapper:
- **`ExtensionFileSystem.of(Path)`**: Wraps any standard Java NIO.2 `Path` (local disk, cloud provider, etc.).
- **`ExtensionFileSystem.of(FileSystem)`**: Wraps any standard Java NIO.2 `FileSystem` (e.g. ZipFileSystem, Jimfs, Cloud NIO.2).
- **`ExtensionFileSystem.inMemory()`**: High-performance in-memory virtual filesystem powered by Google Jimfs (100% compliant with `java.nio.file.FileSystem`, `Path`, and `Files`).
- **`ExtensionFileSystem.ofTempDirectory(prefix)`**: Temporary directory-backed virtual filesystem.
- **NIO.2 Primitives**: Exposes `getRootPath()`, `getFileSystem()`, `getPath(...)`, `resolve(...)`, `walk(...)`, `list(...)`, `openByteChannel(...)`, and supports UTF-8 `Reader`/`Writer`, `InputStream`/`OutputStream`, and scoped `subFileSystem(subPath)`.

---

## Code Examples

### 1. Loading an Extension Manager from Virtual File System

```java
import org.gocfl.ocfl.extension.*;
import org.gocfl.ocfl.extension.io.ExtensionFileSystem;

// 1. Create factory
ExtensionFactory factory = ExtensionFactory.create();

// 2. Wrap virtual or physical directory
ExtensionFileSystem fs = ExtensionFileSystem.inMemory();
ExtensionFileSystem extDir = fs.subFileSystem("extensions");

// Populate extension directory
extDir.subFileSystem("NNNN-gocfl-extension-manager")
      .writeString("config.json", """
      {
        "extensionName": "NNNN-gocfl-extension-manager",
        "sort": {
          "ObjectContentPath": ["NNNN-direct-clean-path-layout", "NNNN-content-subpath"]
        }
      }
      """);

// 3. Load and finalize manager
ExtensionManager manager = factory.loadExtensionManager(extDir);

System.out.println("Active manager: " + manager.getName());
System.out.println("Initial extension: " + manager.getInitial().getExtension());
```

### 2. Registering a Custom Extension

```java
import org.gocfl.ocfl.extension.*;

ExtensionFactory factory = ExtensionFactory.create();

// Register supplier builder and documentation
factory.registerExtension("my-custom-extension", MyCustomExtension::new, "My custom markdown docs");

// Load extension from config
Extension ext = factory.loadExtensionData("{\"extensionName\": \"my-custom-extension\"}", null);
```
