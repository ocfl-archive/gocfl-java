# GOCFL Command Line Interface (CLI)

The `gocfl-cli` module provides a modern, fast, and feature-rich command-line application for managing **Oxford Common File Layout (OCFL)** repositories, objects, and extensions. Built on top of **Picocli 4.x** and **Java 21+**, it offers full parity with the original Go `gocfl-cli` while taking advantage of modern Java virtual threads, NIO.2 filesystems, and type-safe extensibility.

---

## Architecture & Command Structure

The CLI is structured hierarchically using Picocli subcommands, delegating all domain logic to `gocfl-core`, `gocfl-utils`, and `gocfl-extensions`.

```mermaid
graph TD
    CLI["gocfl (GocflCli)<br/>--help, --version"]
    
    INIT["init (InitCommand)<br/>Initializes an empty OCFL storage root"]
    CREATE["create (Planned)<br/>Initializes storage root & ingests object"]
    ADD["add (Planned)<br/>Adds version to object"]
    UPD["update (Planned)<br/>Updates object version"]
    VAL["validate (Planned)<br/>Validates storage root or object"]
    EXTR["extract (Planned)<br/>Extracts object version"]
    STAT["stat (Planned)<br/>Displays OCFL metadata"]
    
    CLI --> INIT
    CLI -.-> CREATE
    CLI -.-> ADD
    CLI -.-> UPD
    CLI -.-> VAL
    CLI -.-> EXTR
    CLI -.-> STAT
    
    INIT --> FACADE["org.gocfl.ocfl.Ocfl<br/>(High-Level Facade)"]
    INIT --> FACTORY["org.gocfl.ocfl.factory.OcflFactory"]
    INIT --> EXT["org.gocfl.extensions.GocflExtensions"]
```

---

## Available Commands

### 1. `init` — Initialize Storage Root

Initializes an empty OCFL storage root at the target path, writing the standard Namaste marker (e.g. `0=ocfl_1.1`), the embedded OCFL specification file (`ocfl_spec_1.1.md`), and optional storage layout extension configurations.

#### Syntax & Options

```text
Usage: gocfl init [-hqV] [-d=<digest>] [--no-compress] [-v=<ocflVersion>]
                  [--default-storageroot-extensions=<folder>] <path>

Initializes an empty OCFL storage root structure

Parameters:
      <path>                 Path to the OCFL storage root directory

Options:
  -d, --digest=<digest>      Digest algorithm for OCFL checksums (sha512, sha256,
                               blake2b-512; default: sha512)
      --default-storageroot-extensions=<folder>
                             Folder with initial extension configurations for new
                               OCFL Storage Root
  -h, --help                 Show this help message and exit.
      --no-compress          Do not compress data in zip file (when creating
                               archive storage roots)
  -q, --quiet                Suppress informative console output
  -v, --ocfl-version=<ocflVersion>
                             OCFL specification version for new storage root (1.0,
                               1.1; 2.0 draft/prepared; default: 1.1)
  -V, --version              Print version information and exit.
```

---

## Command Lifecycle & Data Flow

When executing `gocfl init`, the command performs the following sequence:

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant CLI as GocflCli / InitCommand
    participant Ext as GocflExtensions / ExtensionFactory
    participant Factory as OcflFactory
    participant Root as StorageRoot / Initializer
    participant FS as NIO.2 Filesystem

    User->>CLI: gocfl init ./my-repo --ocfl-version 1.1 -d sha512
    CLI->>CLI: Validate OcflVersion & DigestAlgorithm
    CLI->>FS: Create target directories if missing
    alt Custom Extension Folder provided
        CLI->>Ext: Load extension configs (e.g. pairtree / hashed n-tuple)
        CLI->>Factory: Create FactoryStorageRoot with ExtensionManager
        CLI->>Root: Instantiate & initialize
    else Standard Storage Root
        CLI->>Root: Ocfl.initStorageRoot(path, version, digest)
    end
    Root->>FS: Write 0=ocfl_1.1 (Namaste declaration)
    Root->>FS: Write ocfl_spec_1.1.md (Embedded specification)
    opt Layout extension configured
        Root->>FS: Write ocfl_layout.json & extensions/ config
    end
    CLI-->>User: Exit code 0 + Success summary
```

---

## Examples

### 1. Default Initialization (OCFL 1.1, SHA-512)

```bash
# Terminal execution
gocfl init /data/archive/my-storage-root
```

**Console Output:**
```text
Initialized empty OCFL Storage Root:
  Path:    /data/archive/my-storage-root
  Version: OCFL 1.1
  Digest:  sha512
```

---

### 2. Legacy OCFL 1.0 Initialization with SHA-256

```bash
gocfl init /data/archive/legacy-repo --ocfl-version 1.0 -d sha256
```

---

### 3. Future / Experimental OCFL 2.0 Initialization (Draft / Fragmentary)

```bash
gocfl init /data/archive/nextgen-repo -v 2.0
```

*(Note: OCFL 2.0 is not yet an official release and is included only in a prepared/fragmentary state for future specification readiness).*

---

### 4. Initialization with Custom Layout Extension

To initialize a storage root preconfigured with a storage layout extension (such as `0002-flat-direct-storage-layout` or `0004-hashed-n-tuple-storage-layout`):

```bash
gocfl init /data/archive/layout-repo \
  --default-storageroot-extensions /etc/gocfl/extensions
```

---

## Programmatic Execution in Java

You can invoke the CLI programmatically from any Java application or integration test:

```java
import org.gocfl.cli.GocflCli;

// Execute with arguments and retrieve process exit code (0 = success)
int exitCode = GocflCli.execute("init", "/tmp/my-repo", "--ocfl-version", "1.1", "-d", "sha512");

if (exitCode != 0) {
    System.err.println("Failed to initialize storage root");
}
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| **`0`** | **Success:** Storage root initialized successfully. |
| **`1`** | **Execution Error:** Invalid version, unsupported digest algorithm, filesystem permission issue, or I/O error. |
| **`2`** | **Usage Error:** Picocli parameter parsing failure (e.g. unknown option or missing required parameter). |
