# Distributed Locking & Clustering (`org.objectspace.gocfl.ocfl.lock`)

The `org.objectspace.gocfl.ocfl.lock` package provides a modern, type-safe, and modular locking framework for orchestrating concurrent write operations on OCFL objects. It prevents race conditions, inventory corruptions, and split-brain states when multiple threads, asynchronous tasks, or clustered application nodes ingest or update the same OCFL objects simultaneously.

---

## Architecture & Class Overview

```mermaid
classDiagram
    direction TB

    class ObjectLock {
        <<interface>>
        +lockWrite(String objectId) LockHandle
        +lockWrite(String objectId, Duration timeout) LockHandle
        +doInWriteLock(String objectId, LockAction action) void
        +doInWriteLock(String objectId, LockCallable~T~ callable) T
        +doInWriteLock(String objectId, Duration timeout, LockAction action) void
        +doInWriteLock(String objectId, Duration timeout, LockCallable~T~ callable) T
        +inMemory()$ ObjectLock
        +inMemory(Duration defaultTimeout)$ ObjectLock
        +noOp()$ ObjectLock
    }

    class LockHandle {
        <<interface>>
        +close() void
    }

    class LockAction {
        <<functional interface>>
        +run() void
    }

    class LockCallable~T~ {
        <<functional interface>>
        +call() T
    }

    class InMemoryObjectLock {
        -ConcurrentHashMap locks
        -Duration defaultTimeout
        +lockWrite(String objectId, Duration timeout) LockHandle
        +activeLockCount() int
    }

    class DbObjectLock {
        -DataSource dataSource
        -String tableName
        -Duration leaseDuration
        -Duration waitTimeout
        -ScheduledExecutorService heartbeatExecutor
        +builder()$ Builder
        +lockWrite(String objectId, Duration timeout) LockHandle
    }

    class RedisObjectLock {
        -RedisClientAdapter clientAdapter
        -String keyPrefix
        -Duration leaseDuration
        -Duration waitTimeout
        -ScheduledExecutorService heartbeatExecutor
        +builder()$ Builder
        +lockWrite(String objectId, Duration timeout) LockHandle
    }

    class RedisClientAdapter {
        <<functional interface>>
        +executeCommand(String command, Object... args) Object
    }

    class NoOpObjectLock {
        <<enum>>
        INSTANCE
    }

    class LockException {
        +LockException(String message)
    }

    class LockTimeoutException {
        -String objectId
        -Duration timeout
        +getObjectId() String
        +getTimeout() Duration
    }

    class ObjectLockedException {
        -String objectId
        -String lockOwner
        +getObjectId() String
        +getLockOwner() String
    }

    ObjectLock <|.. InMemoryObjectLock
    ObjectLock <|.. DbObjectLock
    ObjectLock <|.. RedisObjectLock
    ObjectLock <|.. NoOpObjectLock

    ObjectLock ..> LockHandle : creates
    ObjectLock ..> LockAction : executes
    ObjectLock ..> LockCallable : executes
    RedisObjectLock ..> RedisClientAdapter : uses

    LockException <|-- LockTimeoutException
    LockException <|-- ObjectLockedException
    LockHandle --|> AutoCloseable
```

---

## Clustered Deployment Topology

When running in a clustered microservice or container environment (e.g., Kubernetes), multiple application nodes share the same underlying storage root (NFS, Ceph, Lustre, or shared object volume). Using `DbObjectLock` or `RedisObjectLock`, all write operations across nodes are synchronized at the object level:

```mermaid
flowchart TD
    subgraph Nodes ["Clustered Application Instances (Java 21 Virtual Threads)"]
        NodeA["App Instance 1<br/><code>OcflRepository</code>"]
        NodeB["App Instance 2<br/><code>OcflRepository</code>"]
        NodeC["App Instance 3<br/><code>OcflRepository</code>"]
    end

    subgraph LockCoordinator ["Distributed Lock Coordinator"]
        DB[("SQL Database<br/><code>ocfl_object_lock</code><br/>Postgres / MariaDB / H2 / Oracle")]
        Redis[("Redis / Dragonfly / KeyDB<br/><code>SET NX PX + Lua</code>")]
    end

    subgraph StorageLayer ["Shared Storage Root"]
        OCFL[("OCFL Storage Root<br/><code>/data/ocfl-archive</code>")]
    end

    NodeA -->|Acquire / Heartbeat / Release| DB
    NodeB -->|Acquire / Heartbeat / Release| DB
    NodeC -->|Acquire / Heartbeat / Release| Redis

    NodeA -.->|Safe Concurrent Ingest| OCFL
    NodeB -.->|Safe Concurrent Ingest| OCFL
    NodeC -.->|Safe Concurrent Ingest| OCFL

    classDef node fill:#2b4c7e,stroke:#4a90e2,stroke-width:2px,color:#ffffff;
    classDef lock fill:#2d6a4f,stroke:#52b788,stroke-width:2px,color:#ffffff;
    classDef storage fill:#6c584c,stroke:#a98467,stroke-width:2px,color:#ffffff;

    class NodeA,NodeB,NodeC node;
    class DB,Redis lock;
    class OCFL storage;
```

---

## Lock Acquisition & Heartbeat Lifecycle

`DbObjectLock` and `RedisObjectLock` utilize short-term leases (default 60s) with an automatic background heartbeat renewal thread. If an application node crashes, the lease expires automatically, eliminating permanent deadlocks:

```mermaid
sequenceDiagram
    autonumber
    actor Caller as Repository / Application Task
    participant Lock as DbObjectLock / RedisObjectLock
    participant Coord as Database / Redis
    participant Heartbeat as Background Heartbeat Thread
    participant Storage as OCFL Object Storage

    Caller->>Lock: doInWriteLock("ark:/12345/d1", action)
    Lock->>Coord: Acquire Lease (SQL Insert / Redis SET NX PX)
    Coord-->>Lock: Lease Acquired (owner: node-1#thread-42, expires: +60s)
    Lock->>Heartbeat: Schedule Periodic Lease Renewal (every 20s)
    
    Lock->>Caller: execute action.run()
    activate Caller
    Caller->>Storage: Ingest files & update inventory.json
    
    opt Long-Running Ingest / Multi-GB Transfer
        Heartbeat->>Coord: Renew Lease (SQL Update / Lua script)
        Coord-->>Heartbeat: Lease Extended (+60s)
    end
    
    Caller-->>Lock: action finished
    deactivate Caller
    
    Lock->>Heartbeat: Cancel Renewal Task
    Lock->>Coord: Release Lock (SQL Delete / Lua del)
    Coord-->>Lock: Lock Released
    Lock-->>Caller: return
```

---

## Available Lock Implementations

| Implementation | Scope | Concurrency Mechanism | Best For |
|---|---|---|---|
| **`InMemoryObjectLock`** | Single JVM | `ConcurrentHashMap` + `ReentrantLock` with automatic ref-counting and zero-leak cleanup. | Single-instance services, standalone CLI tools, desktop apps, unit/integration tests. |
| **`DbObjectLock`** | Clustered / Multi-Node | SQL database lease table (`ocfl_object_lock`) with heartbeat and multi-dialect DDL/DML. | Clustered deployments already using PostgreSQL, MariaDB, MySQL, H2, SQLite, or Oracle. |
| **`RedisObjectLock`** | Clustered / Multi-Node | Atomic `SET NX PX`, atomic Lua release/heartbeat scripts; native zero-dep RESP socket or modular adapter. | High-throughput distributed clusters, sub-millisecond lock acquisition. |
| **`NoOpObjectLock`** | Bypassed | No-op implementation (`INSTANCE`). | Single-threaded batch processing, migrations where locks are guaranteed externally. |

---

## Usage Guide & Code Examples

### 1. In-Memory Locking (`InMemoryObjectLock`)

`InMemoryObjectLock` tracks locks per OCFL object ID. It uses a fair `ReentrantLock` per identifier and automatically cleans up map entries when reference counts reach zero:

```java
import org.objectspace.gocfl.ocfl.lock.ObjectLock;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import java.nio.file.Path;
import java.time.Duration;

// Option A: Via static factory
ObjectLock lock = ObjectLock.inMemory(Duration.ofMinutes(1));

// Option B: Pass directly into OcflRepository builder
OcflRepository repo = OcflRepository.builder()
        .storageRootPath(Path.of("/data/archive"))
        .withObjectLock(ObjectLock.inMemory())
        .build();
```

---

### 2. Distributed Database Locking (`DbObjectLock`)

`DbObjectLock` coordinates locks through a shared database table. It automatically creates the lock table if configured, detects database dialects, and maintains a lightweight background heartbeat executor for lease extensions:

```java
import org.objectspace.gocfl.ocfl.lock.DbObjectLock;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import javax.sql.DataSource;
import java.time.Duration;

// 1. Build the distributed DB lock
DbObjectLock dbLock = DbObjectLock.builder()
        .dataSource(dataSource)
        .tableName("ocfl_object_lock")            // Default: ocfl_object_lock
        .leaseDuration(Duration.ofSeconds(60))    // Lease duration before auto-expiry
        .waitTimeout(Duration.ofSeconds(15))      // Maximum time to block waiting for a lock
        .autoCreateTable(true)                    // Auto-create table if missing
        .enableHeartbeat(true)                    // Auto-renew lease during long write tasks
        .build();

// 2. Wire into repository
OcflRepository repo = OcflRepository.builder()
        .storageRootPath(Path.of("/shared/archive"))
        .withObjectLock(dbLock)
        .build();
```

#### Supported Database Dialects & Schema
`DbObjectLock` automatically detects and supports:
- **PostgreSQL**: `VARCHAR`, `BIGINT`, `PRIMARY KEY`
- **MariaDB / MySQL**: `VARCHAR(255)`, `BIGINT`, `PRIMARY KEY`
- **H2 / SQLite**: In-memory and embedded SQL engines
- **Oracle / MS SQL**: Standard ANSI SQL-92 compatibility

Standard Table DDL:
```sql
CREATE TABLE ocfl_object_lock (
    object_id VARCHAR(255) NOT NULL,
    lock_owner VARCHAR(255) NOT NULL,
    acquired_at BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    PRIMARY KEY (object_id)
);
```

---

### 3. Distributed Redis Locking (`RedisObjectLock`)

`RedisObjectLock` offers high-speed locking using Redis atomics (`SET key owner NX PX leaseMs`).

#### Option A: Zero-Dependency Embedded RESP Socket Client
No external dependencies (Jedis, Lettuce) required; uses standard Java NIO sockets:

```java
import org.objectspace.gocfl.ocfl.lock.RedisObjectLock;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import java.time.Duration;

RedisObjectLock redisLock = RedisObjectLock.builder()
        .host("redis.cluster.internal")
        .port(6379)
        .password("securePassword")
        .database(0)
        .keyPrefix("ocfl:locks:")
        .leaseDuration(Duration.ofSeconds(30))
        .waitTimeout(Duration.ofSeconds(10))
        .build();

OcflRepository repo = OcflRepository.builder()
        .storageRootPath(Path.of("/shared/archive"))
        .withObjectLock(redisLock)
        .build();
```

#### Option B: Modular Adapter for External Redis Clients
Integrate with existing Redis client libraries (Jedis, Lettuce, Redisson, Spring Data Redis, Quarkus Redis):

```java
import org.objectspace.gocfl.ocfl.lock.RedisClientAdapter;
import org.objectspace.gocfl.ocfl.lock.RedisObjectLock;

// Example with Jedis / Lettuce client
RedisClientAdapter adapter = (command, args) -> {
    return jedis.sendCommand(Protocol.Command.valueOf(command), toStringArray(args));
};

RedisObjectLock customRedisLock = RedisObjectLock.builder()
        .clientAdapter(adapter)
        .keyPrefix("myapp:ocfl:locks:")
        .leaseDuration(Duration.ofSeconds(45))
        .build();
```

---

### 4. Direct Standalone Usage (Functional & Try-With-Resources)

`ObjectLock` can also be used independently of `OcflRepository` for low-level or custom orchestration workflows:

#### Functional Lambdas (`doInWriteLock`)
```java
ObjectLock lock = ObjectLock.inMemory();

// Void action with checked IOException support
lock.doInWriteLock("ark:/12345/d1", () -> {
    // Perform critical mutation
    writer.addData(data, "file.txt");
});

// Value-returning callable
String newVersion = lock.doInWriteLock("ark:/12345/d1", () -> {
    return writer.commit("Add metadata");
});
```

#### Idiomatic Try-With-Resources (`LockHandle`)
```java
try (LockHandle handle = lock.lockWrite("ark:/12345/d1", Duration.ofSeconds(10))) {
    // Lock is held exclusively
    performCustomStorageOperation();
} // Lock automatically released on close()
```

---

### 5. Exception Handling & Error Hierarchy

The locking framework defines a clean exception hierarchy inheriting from `java.io.IOException`:

- **`LockException`**: Base exception for all locking errors.
- **`LockTimeoutException`**: Thrown when acquiring a lock takes longer than the configured `waitTimeout`. Callers can query `e.getObjectId()` and `e.getTimeout()`.
- **`ObjectLockedException`**: Thrown when an object is locked and non-blocking or lease acquisition fails. Callers can query `e.getObjectId()` and `e.getLockOwner()`.

```java
import org.objectspace.gocfl.ocfl.lock.LockTimeoutException;
import org.objectspace.gocfl.ocfl.lock.ObjectLockedException;

try {
    repo.updateObject("ark:/12345/d1", versionInfo, updater -> {
        updater.addData("...", "metadata.json");
    });
} catch (LockTimeoutException e) {
    System.err.println("Could not acquire lock for object " + e.getObjectId() + " within " + e.getTimeout());
} catch (ObjectLockedException e) {
    System.err.println("Object " + e.getObjectId() + " is currently locked by " + e.getLockOwner());
}
```
