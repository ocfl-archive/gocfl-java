# gocfl-core

`gocfl-core` is the core engine of `gocfl-java`, providing the complete domain model and specification logic for the **Oxford Common File Layout (OCFL)** v1.0 and v1.1 (with prepared draft stubs for v2.0).

---

## Included Packages & Architecture

```mermaid
graph TD
    Facade["org.objectspace.gocfl.ocfl (Facade)"] --> Repo["repository (High-Level Facade)"]
    Facade --> V["version"]
    Facade --> VAL["validation"]
    Facade --> INV["inventory"]
    Facade --> LOG["logger"]
    Facade --> EXT["extension"]
    Facade --> SR["storageroot"]
    Facade --> OBJ["object"]
    Facade --> FACT["factory"]
    
    Repo --> SR
    Repo --> OBJ
    SR --> OBJ
    EXT --> SR
    EXT --> OBJ
    INV --> OBJ
```

| Package | Description | Documentation |
|---|---|---|
| **`org.objectspace.gocfl.ocfl`** | High-level orchestration facade and convenience one-liners for loading, initializing, validating, extracting, and version detection. | [**docs/ocfl.md**](docs/ocfl.md) |
| **`org.objectspace.gocfl.ocfl.repository`** | High-level repository abstraction (modeled after `ocfl-java`, optional DX facade) for ingesting, updating, reading, streaming, and validating OCFL objects. | [**docs/repository.md**](docs/repository.md) |
| **`org.objectspace.gocfl.ocfl.lock`** | Distributed locking & clustering framework: Virtual Thread `InMemoryObjectLock`, SQL Lease `DbObjectLock` (Postgres, MariaDB, H2, SQLite, Oracle), and `RedisObjectLock`. | [**docs/lock.md**](docs/lock.md) |
| **`org.objectspace.gocfl.ocfl.cache`** | High-performance inventory caching: Virtual-Thread-safe LRU/TTL `InMemoryInventoryCache` and cluster-wide `RedisInventoryCache`. | [**docs/cache.md**](docs/cache.md) |
| **`org.objectspace.gocfl.ocfl.metadata`** | Cloud-consistency and metadata index layer: transactional `DbObjectMetadataStore` (SQL) and `InMemoryObjectMetadataStore` for fast O(1) lookups and streaming. | [**docs/cache.md**](docs/cache.md) |
| **`org.objectspace.gocfl.ocfl.version`** | OCFL version management (`1.0`, `1.1`, and prepared draft fragments for `2.0`), Namaste declaration file utilities, version comparison operations, and embedded specifications. | [**docs/version.md**](docs/version.md) |
| **`org.objectspace.gocfl.ocfl.validation`** | OCFL validation error & warning codes (`E000`–`E112`, `W000`–`W016`), immutable error instances, dynamic JSON error catalogs, and status collectors. | [**docs/validation.md**](docs/validation.md) |
| **`org.objectspace.gocfl.ocfl.inventory`** | OCFL Inventory (`inventory.json`) representation, Version history, Manifest, State, Fixity blocks, cryptographic digests, and metadata obfuscation. | [**docs/inventory.md**](docs/inventory.md) |
| **`org.objectspace.gocfl.ocfl.logger`** | Structured OCFL logging based on SLF4J 2.0+ Fluent API, contextual key-value pairs, specification version tracking, and integrated validation status collection. | [**docs/logger.md**](docs/logger.md) |
| **`org.objectspace.gocfl.ocfl.extension`** | OCFL extension framework / SPI, hook definitions, and `filesystem-java` helpers (`FileSystemUtils` for `ReadOnlyFileSystem` / `WritableFileSystem`). | [**docs/extension.md**](docs/extension.md) |
| **`org.objectspace.gocfl.extensions`** | Base extension implementations: `org.objectspace.gocfl.extensions.initial` (`initial`) and `org.objectspace.gocfl.extensions.manager` (`NNNN-gocfl-extension-manager`). | [**docs/extension.md**](docs/extension.md) |
| **`org.objectspace.gocfl.ocfl.storageroot`** | Storage Root management, root conformance declarations, layout path mapping, and recursive object folder discovery. | [**docs/storageroot.md**](docs/storageroot.md) |
| **`org.objectspace.gocfl.ocfl.object`** | OCFL Object lifecycle, version mutation (`VersionWriter`), multi-hash streaming with `gocfl-utils`, extraction, and validation. | [**docs/object.md**](docs/object.md) |
| **`org.objectspace.gocfl.ocfl.factory`** | Unified Factory architecture combining object, inventory, storage root, and extension factories across OCFL specification versions (`1.0`, `1.1`, and prepared `2.0` stubs). | [**docs/factory.md**](docs/factory.md) |

---

## Detailed Documentation Files

- [High-Level Facade (`docs/ocfl.md`)](docs/ocfl.md)
- [High-Level Repository Facade (`docs/repository.md`)](docs/repository.md)
- [Distributed Locking & Clustering (`docs/lock.md`)](docs/lock.md)
- [Caching & Cloud Consistency (`docs/cache.md`)](docs/cache.md)
- [OCFL Versions & Namaste (`docs/version.md`)](docs/version.md)
- [Validation & Error Codes (`docs/validation.md`)](docs/validation.md)
- [Inventory & Manifest (`docs/inventory.md`)](docs/inventory.md)
- [OCFL Logger & Diagnostics (`docs/logger.md`)](docs/logger.md)
- [Extension Framework & Base Extensions (`docs/extension.md`)](docs/extension.md)
- [Storage Root Management (`docs/storageroot.md`)](docs/storageroot.md)
- [Object Lifecycle & VersionWriter (`docs/object.md`)](docs/object.md)
- [Unified Factory (`docs/factory.md`)](docs/factory.md)
- [Integration Test Suites & Architecture (`docs/integration_tests.md`)](docs/integration_tests.md)
