---
name: gocfl-java-extensions
description: Guide for implementing, registering, configuring, and testing OCFL extensions in gocfl-java using Extension, ExtensionFactory, GocflExtensionManager, ExternalParam, and ReadOnlyFileSystem/WritableFileSystem.
---

# GOCFL Java Extensions Guide

`gocfl-java` implements a 11-hook OCFL extension SPI (`org.objectspace.gocfl.ocfl.extension`) modeled after `ocfl-archive/gocfl`. Extension configuration I/O uses `ReadOnlyFileSystem` for loading and `WritableFileSystem` for writing.

---

## 1. Core Contracts

- `Extension`:
  - `load(JsonNode data, ReadOnlyFileSystem extFS)` — reads config and optional extension-scoped files.
  - `writeConfig(WritableFileSystem fsys)` — persists `config.json` (use `FileSystemUtils.writeString`).
  - `getExternalParams()` / `setParams(Map<String, String>)` — exposes CLI flags (`--ext-<name>-<param>`) and TOML config entries.
- `ExtensionStorageRootPath`:
  - `buildStorageRootPath(Object storageRoot, String objectId)`
  - `writeLayout(WritableFileSystem fsys)` — writes `ocfl_layout.json`.
- `ExtensionFactory` (`DefaultExtensionFactory`):
  - Auto-registers `initial` (`InitialExtensionImpl`) and `NNNN-gocfl-extension-manager` (`GocflExtensionManager`).
  - `loadExtensionManager(ReadOnlyFileSystem)` / `loadExtensionFile(ReadOnlyFileSystem)` / `loadExtensionData(JsonNode, ReadOnlyFileSystem)`.
  - Use `GocflExtensions.createFactory()` (from `gocfl-extensions`) to register all built-in community extensions.

---

## 2. Hook Interfaces

| Hook Interface | Hook Name | Purpose |
| --- | --- | --- |
| `ExtensionStorageRootPath` | `StorageRootPath` | Object ID → storage path & `ocfl_layout.json` |
| `ExtensionObjectContentPath` | `ObjectContentPath` | Transform content paths inside versions |
| `ExtensionObjectStatePath` | `ObjectStatePath` | Transform logical paths in state block |
| `ExtensionObjectExtractPath` | `ObjectExtractPath` | Transform paths during extraction |
| `ExtensionContentChange` | `ContentChange` | Before/after file add/update/delete |
| `ExtensionObjectChange` | `ObjectChange` | Before/after version update |
| `ExtensionFixityDigest` | `FixityDigest` | Additional fixity digest algorithms |
| `ExtensionMetadata` | `Metadata` | Emit metadata during reporting |
| `ExtensionArea` | `Area` | Resolve relative paths for content areas |
| `ExtensionStream` | `Stream` | Stream interception / transformation |
| `ExtensionNewVersion` | `Version` | Decide whether new versions are created |

---

## 3. Minimal Custom Extension Pattern

```java
import com.fasterxml.jackson.databind.JsonNode;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import java.io.IOException;
import java.util.Map;

public class CustomExtension implements Extension {
    private OcflLogger logger = OcflLogger.nop();

    @Override public String getName() { return "custom-extension-001"; }
    @Override public Object getConfig() { return Map.of("extensionName", getName()); }
    @Override public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {}
    @Override public void writeConfig(WritableFileSystem fsys) throws IOException {
        FileSystemUtils.writeString(fsys, "config.json", "{\"extensionName\": \"custom-extension-001\"}");
    }
    @Override public boolean isRegistered() { return true; }
    @Override public void terminate() {}
    @Override public Extension withLogger(OcflLogger logger) { this.logger = logger; return this; }
    @Override public OcflLogger getLogger() { return logger; }
}
```

---

## 4. Testing Extensions

- Prefer `new MemoryFileSystem()` (`filesystem-memory`) + `FileSystemUtils.subWrite(fs, extName)` for fast unit tests.
- Keep `load(...)` strictly read-only (`ReadOnlyFileSystem`) and `writeConfig(...)` / `writeLayout(...)` writable (`WritableFileSystem`).
- See `gocfl-core/docs/extension.md` and `gocfl-extensions/docs/extensions.md` for full specifications and examples.
