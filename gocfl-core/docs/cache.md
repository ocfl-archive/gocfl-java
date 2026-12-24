# Caching & Cloud Consistency (`org.objectspace.gocfl.ocfl.cache` & `org.objectspace.gocfl.ocfl.metadata`)

This document describes the caching subsystem and cloud-consistency metadata layer in `gocfl-core`. These components provide optional performance optimizations for read-heavy workloads, S3/storage roundtrip reduction, and metadata indexing.

> ⚠️ **Archival Architecture Notice & Recommendation**:
> In digital preservation and production archival environments (OAIS-aligned workflows), using a separate, standalone inventory cache is **not recommended**.
> Instead, operational and discovery tasks (such as object lookups, metadata tracking, state management, existence checks, and catalog search) should be connected with and handled by the authoritative **Archival Information System (Archivsystem)** or preservation repository catalog.

---

## 1. Architectural Guidance: Cache vs. Archivsystem Integration

Before enabling an in-memory or Redis inventory cache, consider the role of OCFL in a digital preservation architecture:

### Why standalone caching is not recommended in production archives:
1. **Authoritative Single Source of Truth**:
   The Archival Management System (*Archivsystem*) or archival catalog is the authoritative owner of AIP/DIP lifecycles, descriptive metadata, and ingestion workflows. Maintaining a separate, independent cache layer introduces duplicate state and increases the risk of stale inventory reads, cache invalidation race conditions, or cache incoherence.
2. **OCFL Design & Durability Principles**:
   OCFL storage roots are designed as durable, self-contained, and immutable digital preservation stores where the `inventory.json` files on storage are the canonical source of truth. Connecting object lookups, access tracking, and search indexing to the archival management system's database preserves data integrity and conforms to standard archival preservation models (e.g. OAIS).
3. **Multi-Client & Multi-Pipeline Safety**:
   In distributed archival environments where multiple ingest workers, microservices, or administrative tools interact with the same OCFL storage root, independent local or transient caches can easily become out of sync. Delegating state tracking to the central archival system ensures consistent global state across all services.
4. **When `InventoryCache` may still be used**:
   The `InventoryCache` SPI (such as `InMemoryInventoryCache` or `RedisInventoryCache`) is provided primarily for isolated batch processing, benchmarking, or transient CLI utilities where no overarching archival system is present. For production long-term archives, the default stateless behavior (`NoOpInventoryCache`) combined with direct archival catalog integration is the recommended pattern.

---

## 2. Architectural Overview

In distributed architectures and cloud object storage environments (such as Amazon S3, MinIO, Ceph, Google Cloud Storage, or Azure Blob), reading and parsing `inventory.json` documents for every metadata inquiry introduces network latency and deserialization overhead. Furthermore, storage listing operations (`ListObjectsV2`) can be slow across large repositories with hundreds of thousands of objects.

`gocfl-core` provides two complementary abstractions:
1. **`InventoryCache`**: A high-throughput caching SPI for deserialized `Inventory` and manifest documents.
2. **`ObjectMetadataStore`**: A transactional metadata index (relational SQL or in-memory) for $O(1)$ lookups, strong read-after-write consistency, and fast pagination.

```mermaid
flowchart TD
    subgraph ClientLayer["Application / Service Layer"]
        App["Web Service / Ingest Worker"]
        Repo["OcflRepository Facade"]
    end

    subgraph Coordination["Locking & Invalidation"]
        Lock["ObjectLock<br/>(InMemory / DbObjectLock / Redis)"]
    end

    subgraph CachingSubsystem["Caching & Metadata Subsystem"]
        ICache["InventoryCache (SPI)"]
        MemCache["InMemoryInventoryCache<br/>(Virtual-Thread-safe LRU / TTL)"]
        RedisCache["RedisInventoryCache<br/>(Cluster-wide JSON Cache)"]
        
        MetaStore["ObjectMetadataStore (SPI)"]
        DbMeta["DbObjectMetadataStore<br/>(SQL: Postgres, MariaDB, SQLite, H2, Oracle)"]
        MemMeta["InMemoryObjectMetadataStore"]
    end

    subgraph StorageLayer["Storage Backends"]
        Storage["StorageRoot / ReadOnlyFileSystem & WritableFileSystem<br/>(Local Disk, S3, Memory)"]
    end

    App --> Repo
    Repo --> Lock
    Repo --> ICache
    ICache -.-> MemCache
    ICache -.-> RedisCache
    Repo --> MetaStore
    MetaStore -.-> DbMeta
    MetaStore -.-> MemMeta
    Repo --> Storage
```

---

## 3. Reading & Writing Pipeline with Cache & Metadata Store

```mermaid
sequenceDiagram
    autonumber
    actor Caller as Service / Web Node
    participant Repo as OcflRepository
    participant Cache as InventoryCache
    participant Meta as ObjectMetadataStore
    participant Lock as ObjectLock
    participant S3 as Storage Root (S3 / Local FS)

    Note over Caller,S3: 1. Fast Cached Read (describeObject / findObject)
    Caller->>Repo: describeObject("item-001")
    Repo->>Cache: get("item-001")
    alt Cache Hit
        Cache-->>Repo: Cached Inventory
    else Cache Miss
        opt Metadata Store active
            Repo->>Meta: containsObject("item-001")
            Meta-->>Repo: true
        end
        Repo->>S3: Read 'item-001/inventory.json'
        S3-->>Repo: Raw JSON bytes
        Repo->>Cache: put(parsedInventory)
        opt Metadata Store active
            Repo->>Meta: putMetadata(extractedMetadata)
        end
    end
    Repo-->>Caller: ObjectDetails (versions, HEAD files, digests)

    Note over Caller,S3: 2. Write Pipeline with Automatic Invalidation
    Caller->>Repo: updateObject("item-001", info, updater -> ...)
    Repo->>Lock: doInWriteLock("item-001")
    Repo->>S3: Commit new version (v2) & sidecars
    S3-->>Repo: Version committed
    Repo->>Cache: put(newHeadInventory)
    opt Metadata Store active
        Repo->>Meta: putMetadata(head: v2, digest, lastModified)
    end
    Repo->>Lock: releaseLock("item-001")
    Repo-->>Caller: Commit OK
```

---

## 4. High-Level Repository Configuration

The caching layer and metadata index are integrated into the `OcflRepository.builder()`:

```java
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.cache.InventoryCache;
import org.objectspace.gocfl.ocfl.lock.DbObjectLock;
import org.objectspace.gocfl.ocfl.metadata.DbObjectMetadataStore;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.time.Duration;

// 1. Setup shared SQL DataSource and In-Memory Cache
DataSource dataSource = getProductionDataSource();

OcflRepository repo = OcflRepository.builder()
        .withPath(Path.of("/data/storage-root"))
        // Enterprise write locking
        .withObjectLock(DbObjectLock.of(dataSource))
        // High-performance in-memory cache (10,000 entries, 30 min TTL)
        .withInventoryCache(InventoryCache.inMemory(10_000, Duration.ofMinutes(30)))
        // Database-backed metadata consistency store for fast O(1) lookups
        .withMetadataStore(DbObjectMetadataStore.of(dataSource))
        .build();
```

---

## 5. `InventoryCache` Implementations

### 5.1. `InMemoryInventoryCache`
- **Virtual-Thread-Safe**: Uses `ConcurrentHashMap` with non-blocking atomic timestamps, eliminating carrier thread pinning.
- **Configurable Eviction**: LRU capacity eviction and TTL expiration (`expireAfterWrite`).
- **Zero Dependencies**: Included directly in `gocfl-core`.

```java
// Create in-memory cache with 25,000 entries and 1 hour TTL
InventoryCache cache = InventoryCache.inMemory(25_000, Duration.ofHours(1));
```

### 5.2. `RedisInventoryCache`
- **Clustered Cache Sharing**: Nodes instantly share parsed inventory states.
- **Pluggable Adapter**: Can use the built-in zero-dependency socket client (standalone Redis, KeyDB, Valkey, password auth, TLS) or any client framework (`Jedis`, `Lettuce`, `Redisson`, `Spring Data Redis`, `Quarkus`) via `RedisClientAdapter`.

```java
// Option A: Built-in socket client
InventoryCache redisCache = InventoryCache.redis("redis.internal.org", 6379);

// Option B: External Lettuce / Jedis client
InventoryCache customRedisCache = InventoryCache.redis((cmd, args) -> {
    return lettuceClient.sync().dispatch(cmd, args);
});
```

---

## 6. `ObjectMetadataStore` & Cloud Consistency

When operating on S3 backends, `ObjectMetadataStore` stores a lightweight, indexed table of object locations, HEAD versions, and digests:

### SQL Schema (`ocfl_object_metadata`)
`DbObjectMetadataStore` automatically creates and manages the following table across PostgreSQL, MariaDB/MySQL, SQLite, H2, and Oracle:

```sql
CREATE TABLE ocfl_object_metadata (
    object_id VARCHAR(512) PRIMARY KEY,
    head_version VARCHAR(32) NOT NULL,
    ocfl_version VARCHAR(16) NOT NULL,
    inventory_digest VARCHAR(256) NOT NULL,
    digest_algorithm VARCHAR(32) NOT NULL,
    storage_path VARCHAR(1024) NOT NULL,
    last_modified TIMESTAMP NOT NULL
);
CREATE INDEX idx_ocfl_meta_last_mod ON ocfl_object_metadata(last_modified);
```

### Benefits:
- **Instant `containsObject(id)`**: Does not require checking storage paths or sending S3 `HeadObject` calls.
- **Scalable `streamObjectIds()`**: Streams IDs from indexed SQL tables rather than paginating through millions of S3 keys.
- **Read-After-Write Consistency**: Writes update the metadata table atomar within the write lock scope.

---

## 7. Low-Level API Pass-Through

For batch processors, CLI commands, or custom ingest tools that operate directly on low-level `OcflObject` primitives, `InventoryCache` can be passed directly to `Ocfl.loadObject`:

```java
// Low-level load with cache population
ReadOnlyFileSystem objFS = FileSystemUtils.subRead(storageRoot.getReadFS(), relFolder);
OcflObject obj = Ocfl.loadObject(objFS, inventoryCache, logger);
```

- When `inventoryCache` is provided, `DefaultObjectLoader` automatically populates the cache with the parsed `Inventory`.
- Low-level primitives remain strictly **stateless by default** when no cache is supplied.
