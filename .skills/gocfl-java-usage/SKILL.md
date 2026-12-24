---
name: gocfl-java-usage
description: Guide for using gocfl-java (gocfl-core, gocfl-utils, gocfl-extensions) to create, read, update, extract, and validate OCFL repositories, storage roots, and objects using ReadOnlyFileSystem and WritableFileSystem from filesystem-java.
---

# GOCFL Java Usage Guide

`gocfl-java` is a Java 21+ multi-module port of [`ocfl-archive/gocfl`](https://github.com/ocfl-archive/gocfl) for the **Oxford Common File Layout (OCFL)** specification (1.0, 1.1, and prepared 2.0 stubs). All storage I/O uses `org.objectspace.filesystem.ReadOnlyFileSystem` and `WritableFileSystem` from `filesystem-java` (no `ExtensionFileSystem`, no `jimfs` in core).

---

## 1. Maven Modules & Dependencies

- `gocfl-utils` — concurrent stream fan-out (`ConcurrentWriter`) and multi-hash checksums (`ChecksumOutputStream`).
- `gocfl-core` — OCFL engine (`Ocfl`, `OcflRepository`, `StorageRoot`, `OcflObject`, `VersionWriter`, `ExtensionFactory`, `FileSystemUtils`). Depends only on `filesystem-core` at compile scope (`filesystem-memory` is test-only).
- `gocfl-extensions` — standard & community OCFL extensions (layouts `0002`–`0012`, digests `0001`/`0009`, `content-subpath`, `indexer`, `metafile`, `mets`, `thumbnail`, `timestamp`, `filesystem`).
- `gocfl-examples` — runnable quickstart examples.
- `gocfl-cli` — Picocli CLI with `filesystem-s3` (`S3FileSystem`) support for `s3://` and `s3x://`.

Requirements: **JDK 21+** and **Maven 3.9+**.

```powershell
.\mvnw.cmd test
```

---

## 2. Filesystem Abstraction (`filesystem-java` + `FileSystemUtils`)

`gocfl-core` enforces compile-time RO/RW separation:
- **Read operations** accept `org.objectspace.filesystem.ReadOnlyFileSystem`.
- **Write operations** accept `org.objectspace.filesystem.WritableFileSystem`.
- **`org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils`** provides shared helpers:
  - `openLocal(Path)` / `openLocalReadOnly(Path)` — open `LocalFileSystem` (creates missing directory for write access).
  - `subRead(fs, subPath)` / `subWrite(fs, subPath)` — scoped sub-filesystem views (creates missing dir for `subWrite`).
  - `exists`, `isDirectory`, `isRegularFile`, `size`, `list`, `listDirectories`, `listEntries`, `walk`, `walkFiles`.
  - `readString`, `readAllBytes`, `writeString`, `writeBytes`, `openReader`, `createWriter`, `openInputStream`, `createOutputStream`, `copy`, `delete`, `deleteIfExists`.
- **In-memory testing**: Use `new MemoryFileSystem()` from `org.objectspace:filesystem-memory` (`test` scope).
  - Note: `ReadOnlyFileSystem` paths disallow `:` — without a storage-layout extension, use path-safe object IDs (e.g. `mem-obj1`, not `urn:mem:obj1`) in `MemoryFileSystem` tests.

---

## 3. Common Workflows

### High-Level Repository API (`OcflRepository`)

```java
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

try (WritableFileSystem memFS = new MemoryFileSystem();
     OcflRepository repo = Ocfl.createRepository(memFS, OcflVersion.V1_1, DigestAlgorithm.SHA512)) {

    repo.updateObject("book-001", VersionInfo.of("Initial commit", "Alice", "mailto:alice@example.org"), updater -> {
        updater.addData("Hello OCFL\n", "docs/readme.txt");
    });

    String content = repo.readString("book-001", "docs/readme.txt");
    var status = repo.validateObject("book-001");
    assert status.isValid();
}
```

### Low-Level Primitives (`StorageRoot` / `OcflObject` / `VersionWriter`)

```java
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.nio.file.Path;
import java.util.List;

WritableFileSystem fs = FileSystemUtils.openLocal(Path.of("/data/obj1"));
OcflObject obj = OcflObject.forVersion(OcflVersion.V1_1).withWriteFS(fs);
obj.getInitializer().init("ark:/12345/bcd987", DigestAlgorithm.SHA512, List.of(DigestAlgorithm.MD5));

try (VersionWriter vw = obj.startUpdate("v1", "Alice", "mailto:alice@example.org", false)) {
    vw.addData("Hello\n", "notes.txt");
}
```

---

## 4. Key Documentation Links

- `README.md` — overview & module table
- `gocfl-core/docs/ocfl.md` — `Ocfl` facade
- `gocfl-core/docs/repository.md` — `OcflRepository`, locking, caching, upgrades
- `gocfl-core/docs/object.md` & `gocfl-core/docs/storageroot.md` — low-level lifecycle
- `gocfl-core/docs/extension.md` — extensions & `FileSystemUtils`
- `gocfl-core/docs/integration_tests.md` — test suites
