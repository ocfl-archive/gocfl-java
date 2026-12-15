# OCFL Extension Framework Documentation

The `org.objectspace.gocfl.ocfl.extension` package provides the core interfaces, configuration models, virtual file system abstractions, and management logic for OCFL community and custom extensions, ported from Go's `gocfl/pkg/ocfl/extension` and `gocfl/pkg/extensions`.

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
        +getExternalParams() List~ExternalParam~
        +writeConfig(ExtensionFileSystem)
        +isRegistered() boolean
        +terminate()
        +withLogger(OcflLogger) Extension
        +getLogger() OcflLogger
    }

    class ExternalParam {
        +getExtension() String
        +getFunctions() List~String~
        +getParam() String
        +getDescription() String
        +getDefaultValue() String
        +isRequired() boolean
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

## Extension Registration & Custom Extension Development

### 1. Built-in Extensions Auto-Registration
The built-in base extensions (`initial` and `NNNN-gocfl-extension-manager`) are **automatically registered** upon construction of `DefaultExtensionFactory`:

```java
// DefaultExtensionFactory.java (internal constructor initialization)
private void registerBuiltInExtensions() {
    registerExtension(InitialExtensionImpl.NAME, InitialExtensionImpl::new, InitialExtensionImpl.SPECIFICATION_DOC);
    registerExtension(GocflExtensionManager.NAME, GocflExtensionManager::new, GocflExtensionManager.SPECIFICATION_DOC);
}
```

Whenever you instantiate a factory via `ExtensionFactory.create()` or `ExtensionFactory.getDefault()`, both `initial` and `NNNN-gocfl-extension-manager` are immediately ready to resolve and load extension configurations.

---

### 2. How to Implement a New Custom or Community Extension

To create a new extension (e.g. a storage layout or metadata hook), follow these 3 steps:

#### Step A: Implement the `Extension` Interface and Desired Hooks
Implement `org.objectspace.gocfl.ocfl.extension.Extension` along with any specific hook interfaces (such as `ExtensionStorageRootPath` for storage layouts or `ExtensionContentChange` for change listeners).

```java
package org.objectspace.gocfl.extensions.layout.pairtree;

import com.fasterxml.jackson.databind.JsonNode;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionStorageRootPath;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.util.Map;

public class PairTreeExtension implements Extension, ExtensionStorageRootPath {

    public static final String NAME = "0002-layout-pairtree";

    private String prefix = "";
    private OcflLogger logger = OcflLogger.nop();

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public Object getConfig() {
        return Map.of("extensionName", NAME, "prefix", prefix);
    }

    @Override
    public void load(JsonNode data, ExtensionFileSystem extFS) throws IOException {
        if (data != null && data.has("prefix")) {
            this.prefix = data.get("prefix").asText();
        }
    }

    @Override
    public void writeConfig(ExtensionFileSystem fsys) throws IOException {
        fsys.writeString("config.json", "{\"extensionName\": \"" + NAME + "\", \"prefix\": \"" + prefix + "\"}");
    }

    @Override
    public boolean isRegistered() {
        return true;
    }

    @Override
    public void terminate() {
        // Resource cleanup if needed
    }

    @Override
    public Extension withLogger(OcflLogger logger) {
        this.logger = logger != null ? logger : OcflLogger.nop();
        return this;
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    // --- Hook Implementation ---
    @Override
    public String buildStorageRootPath(Object storageRoot, String id) {
        // Transform object ID to PairTree path structure
        return "pairtree_root/" + id.replaceAll("(?<=..)(..)", "/$1") + "/" + id;
    }

    @Override
    public void writeLayout(ExtensionFileSystem fsys) throws IOException {
        fsys.writeString("ocfl_layout.json", """
        {
          "extension": "0002-layout-pairtree",
          "description": "PairTree Storage Root Layout"
        }
        """);
    }
}
```

---

#### Step B: Register the Extension with `ExtensionFactory`

You can register your new extension with an `ExtensionFactory` using `registerExtension` or `addCreator`:

```java
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;

// 1. Create or obtain the factory
ExtensionFactory factory = ExtensionFactory.create();

// 2. Register with a constructor Supplier and Markdown documentation
factory.registerExtension(
    PairTreeExtension.NAME,
    PairTreeExtension::new,
    "# PairTree Extension Specification\nEncodes object IDs into pairtree paths."
);
```

---

#### Step C: Configure Default Extensions for Storage Roots or Objects (Optional)

If your extension should always be active by default when creating new storage roots or objects, register it as a default extension:

```java
// Register as default for newly created storage roots
factory.addStorageRootDefaultExtension(new PairTreeExtension());

// Or register as default for newly created objects
factory.addObjectDefaultExtension(new MyObjectExtension());
```

---

## Dynamic CLI Parameters (`ExternalParam`)

Extensions can expose external parameters to the command-line interface (`gocfl-cli`) and runtime environment by implementing `Extension.getExternalParams()`.

### `ExternalParam` Specification

Each `ExternalParam` defines:
- **`extension`**: Name of the declaring extension (e.g., `"NNNN-metafile"`).
- **`functions`**: List of CLI subcommands where the parameter applies (e.g. `List.of("add", "update", "create")` or `List.of("extract")`).
- **`param`**: Parameter identifier (e.g., `"source"`, `"target"`, `"tsa"`).
- **`description`**: Help text shown in the CLI help overview (`--help`).
- **`defaultValue`**: Optional default value.
- **`required`**: Whether execution should fail if the parameter is absent when the extension is active.

### Example Implementation in an Extension

```java
public class MyMetadataExtension implements Extension, ExtensionObjectChange {
    public static final String NAME = "NNNN-my-metadata";
    private URI metadataUrl;

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public List<ExternalParam> getExternalParams() {
        ExternalParam sourceParam = new ExternalParam(
            NAME,
            List.of("create", "add", "update"),
            "source",
            "URL or path to metadata file (supports $ID placeholder)",
            ""
        );
        sourceParam.setRequired(true);
        return List.of(sourceParam);
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params != null) {
            String val = params.get("ext-" + NAME + "-source");
            if (val == null || val.isBlank()) {
                val = params.get("source");
            }
            if (val != null && !val.isBlank()) {
                this.metadataUrl = URI.create(val.trim());
            }
        }
    }
}
```

In `gocfl-cli`, this parameter is automatically available as `--ext-NNNN-my-metadata-source=<value>` on `create`, `add`, and `update` commands, and can alternatively be configured in `gocfl.toml` under `[extension.NNNN-my-metadata] source = "..."`.

---

## Code Examples

### 1. Loading an Extension Manager from Virtual File System

```java
import org.objectspace.gocfl.ocfl.extension.*;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;

// 1. Create factory (built-ins 'initial' and 'NNNN-gocfl-extension-manager' are ready)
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

### 2. Registering and Using a Custom Extension

```java
import org.objectspace.gocfl.ocfl.extension.*;

ExtensionFactory factory = ExtensionFactory.create();

// Register supplier builder and documentation
factory.registerExtension("my-custom-extension", MyCustomExtension::new, "My custom markdown docs");

// Load extension from config JSON string
Extension ext = factory.loadExtensionData("{\"extensionName\": \"my-custom-extension\"}", null);

System.out.println("Loaded custom extension: " + ext.getName());
System.out.println("Registered doc: " + factory.getExtensionDocs().get("my-custom-extension"));
```

---

### 3. Setting Initial Extensions for Storage Roots and Objects (CLI Equivalent)

In `gocfl-cli`, default template folders are configured via `storagerootextensions` (in `[init]`) and `objectextensions` (in `[add]`). In Java code, the same templates are passed via `ExtensionFileSystem`:

#### Storage-Root Extensions:
```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.nio.file.Path;
import java.util.Map;

// Template folder containing storageroot extension configs
ExtensionFileSystem rootExtFS = ExtensionFileSystem.of(Path.of("/path/to/storagerootextensions"));

StorageRoot storageRoot = Ocfl.initStorageRoot(
    Path.of("/data/archive"),
    OcflVersion.V1_1,
    DigestAlgorithm.SHA512,
    Map.of(),
    rootExtFS,
    OcflLogger.nop()
);

OcflRepository repo = OcflRepository.builder()
    .withStorageRoot(storageRoot)
    .build();
```

#### Object Extensions:
```java
// Template folder containing object extension configs
ExtensionFileSystem objExtFS = ExtensionFileSystem.of(Path.of("/path/to/objectextensions"));

String objectId = "urn:item:001";
String relFolder = repo.getStorageRoot().idToFolder(objectId);
ExtensionFileSystem objWriteFS = repo.getStorageRoot().getWriteFS().subFileSystem(relFolder);

Ocfl.initObject(
    objWriteFS,
    OcflVersion.V1_1,
    objectId,
    DigestAlgorithm.SHA512,
    Map.of(),
    objExtFS,
    OcflLogger.nop()
);
```
