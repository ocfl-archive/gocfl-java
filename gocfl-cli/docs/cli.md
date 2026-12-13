# GOCFL Command Line Interface (CLI)

The `gocfl-cli` module provides a modern, fast, and feature-rich command-line application for managing **Oxford Common File Layout (OCFL)** repositories, objects, and extensions. Built on top of **Picocli 4.x** and **Java 21+**, it offers full parity with the original Go `gocfl-cli` while taking advantage of modern Java virtual threads, NIO.2 filesystems, and type-safe extensibility.

---

## Architecture & Command Structure

The CLI is structured hierarchically using Picocli subcommands, delegating all domain logic to `gocfl-core`, `gocfl-utils`, and `gocfl-extensions`.

```mermaid
graph TD
    CLI["gocfl (GocflCli)<br/>--help, --version"]
    
    INIT["init (InitCommand)<br/>Initializes an empty OCFL storage root"]
    ADD["add (AddCommand)<br/>Adds new object to existing storage root"]
    INITCONF["initconfig (InitConfigCommand)<br/>Extracts user config & extension templates"]
    CREATE["create (Planned)<br/>Initializes storage root & ingests object"]
    UPD["update (Planned)<br/>Updates object version"]
    VAL["validate (Planned)<br/>Validates storage root or object"]
    EXTR["extract (Planned)<br/>Extracts object version"]
    STAT["stat (Planned)<br/>Displays OCFL metadata"]
    
    CLI --> INIT
    CLI --> ADD
    CLI --> INITCONF
    CLI -.-> CREATE
    CLI -.-> UPD
    CLI -.-> VAL
    CLI -.-> EXTR
    CLI -.-> STAT
    
    INIT --> FACADE["org.gocfl.ocfl.Ocfl<br/>(High-Level Facade)"]
    INIT --> FACTORY["org.gocfl.ocfl.factory.OcflFactory"]
    INIT --> EXT["org.gocfl.extensions.GocflExtensions"]

    ADD --> FACADE
    ADD --> FACTORY
    ADD --> EXT

    INITCONF --> TEMPLATES["org.gocfl.cli.config.DefaultTemplates"]
```

---

## TOML Configuration Support

`gocfl-cli` fully supports the TOML configuration format from the original Go `gocfl` library, allowing you to configure default commit authors, messages, fixity algorithms, layout extensions, and storage roots.

### Configuration Hierarchy & Resolution

When executing commands, settings are resolved with the following precedence:

1. **CLI Arguments & Options:** Explicit command-line flags (e.g. `-u "Jane Doe"`, `-d sha256`, `-m "Custom message"`) always take highest precedence.
2. **Custom TOML Config File:** Specified via `--config` / `-c <file>`.
3. **Default TOML Search Paths:** Auto-discovered if present:
   - `~/gocfl/gocfl.toml` (in user home directory)
   - `/etc/gocfl.toml`
   - `/opt/gocfl/gocfl.toml`
4. **Embedded `default.toml`:** Base configuration bundled inside the JAR (`default.toml`), matching Go `gocfl` defaults.

```mermaid
graph TD
    CLI["1. CLI Flags<br/>(--user-name, --message, -d, etc.)"] --> RES["Resolved Effective Settings"]
    CUSTOM["2. Custom Config File<br/>(--config / -c <file>)"] --> RES
    DEF_SEARCH["3. Standard Search Paths<br/>(~/gocfl/gocfl.toml)"] --> RES
    EMBED["4. Embedded default.toml<br/>(Bundled in JAR)"] --> RES
```

### Example `gocfl.toml`

```toml
LogLevel = "INFO"
DefaultArea = "content"

[Init]
OCFLVersion = "1.1"
DigestAlgorithm = "sha512"

[Add]
UserName = "Jürgen Enge"
UserAddress = "mailto:juergen@info-age.net"
Message = "Initial commit"
Fixity = ["sha256", "sha1", "md5"]
DigestAlgorithm = "sha512"
Deduplicate = false

[Update]
UserName = "Jürgen Enge"
UserAddress = "mailto:juergen@info-age.net"
Message = "Update object"
Deduplicate = true
Echo = true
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

### 2. `add` — Add Object to Storage Root

Opens an existing OCFL storage root and creates a new object with an initial version (`v1`) containing all files from the specified source folder. If an object with the given ID already exists in the storage root, an error is returned.

#### Syntax & Options

```text
Usage: gocfl add [-hqV] [--deduplicate] [-d=<digest>] [-f=<algorithms>]
                 -i=<id> -m=<message> [--no-compress] -u=<name> -a=<address>
                 [--default-object-extensions=<folder>] <storage-root> <source-path>

Adds a new object to an existing OCFL storage root

Parameters:
      <storage-root>         Path to the OCFL storage root directory
      <source-path>          Path to the source folder containing files to add

Options:
  -a, --user-address=<address>
                             User address (email or URI) for the new object version
  -d, --digest=<digest>      Digest algorithm for OCFL checksums (sha512, sha256,
                               blake2b-512; default: sha512)
      --deduplicate          Check and deduplicate files with identical checksums
      --default-object-extensions=<folder>
                             Folder with initial extension configurations for new
                               OCFL objects
  -f, --fixity=<algorithms>  Comma-separated list of digest algorithms for fixity
                               (e.g. sha256,md5)
  -h, --help                 Show this help message and exit.
  -i, --object-id=<id>       Object ID for the new OCFL object
  -m, --message=<message>    Commit message for the new object version
      --no-compress          Do not compress data in zip file
  -q, --quiet                Suppress informative console output
  -u, --user-name=<name>     User name for the new object version
  -V, --version              Print version information and exit.
```

---

#### `add` Command Lifecycle & Data Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant CLI as GocflCli / AddCommand
    participant Ext as GocflExtensions / ExtensionFactory
    participant Root as StorageRoot
    participant Obj as OcflObject / VersionWriter
    participant FS as NIO.2 Filesystem

    User->>CLI: gocfl add ./my-repo ./data -i "urn:obj:1" -m "Initial" -u "Alice" -a "mailto:alice@example.org"
    CLI->>FS: Check storage root and source path existence
    CLI->>Ext: Initialize ExtensionFactory & load object default extensions
    CLI->>Root: Ocfl.loadStorageRoot(storageRootPath, factory)
    CLI->>Root: Check root.objectExists(objectId)
    alt Object already exists
        CLI-->>User: Exit code 1 (Error: Object already exists)
    else Object is new
        CLI->>Root: root.idToFolder(objectId) -> compute object target path
        CLI->>Obj: Ocfl.initObject(objPath, id, version, digest, factory)
        CLI->>Obj: obj.startUpdate(message, userName, userAddress)
        Obj->>FS: Stream files from source path, compute primary & fixity digests
        Obj->>FS: Write v1/content/, v1/inventory.json, inventory.json & sidecars
        Obj->>FS: Write 0=ocfl_object_1.x Namaste marker
        CLI-->>User: Exit code 0 + Success confirmation
    end
```

---

### 3. `initconfig` — Initialize User Configuration & Extension Templates

Initializes the GOCFL user configuration directory (default: `~/gocfl`), creates a customized `gocfl.toml` file, and extracts all default extension configuration templates (for storage roots and objects) and helper scripts.

#### Syntax & Options

```text
Usage: gocfl initconfig [-fhqV] [--extension-folder=<folder>] [--extensions]
                        [--fullconfig] [--script-folder=<folder>] [--scripts]
                        [-t=<file>] [<config-folder>]

Initializes GOCFL user configuration and extracts extension templates

Parameters:
      [<config-folder>]      Target configuration folder (default: ~/gocfl)

Options:
      --extension-folder=<folder>
                             Subfolder for extension templates (default: extensions)
      --extensions           Extract extension templates (default: true)
  -f, --force                Overwrite existing configuration and template files
      --fullconfig           Store all configuration options instead of minimal configuration
  -h, --help                 Show this help message and exit.
  -q, --quiet                Suppress informative console output
      --script-folder=<folder>
                             Subfolder for extension scripts (default: scripts)
      --scripts              Extract extension scripts (default: true)
  -t, --toml=<file>          Name of TOML config file (default: gocfl.toml)
  -V, --version              Print version information and exit.
```

#### `initconfig` Lifecycle & Data Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant CLI as GocflCli / InitConfigCommand
    participant Templates as DefaultTemplates
    participant FS as NIO.2 Filesystem

    User->>CLI: gocfl initconfig ~/gocfl
    CLI->>FS: Create target config folder (~/gocfl) if missing
    opt Extract extension templates (default: true)
        CLI->>Templates: extractExtensionTemplates(~/gocfl/extensions)
        Templates->>FS: Write extensions/storageroot/ and extensions/object/ templates
    end
    opt Extract script templates (default: true)
        CLI->>Templates: extractScriptTemplates(~/gocfl/scripts)
        Templates->>FS: Write helper scripts (pdf2thumb, video2thumb)
    end
    CLI->>Templates: loadDefaultToml()
    CLI->>FS: Write ~/gocfl/gocfl.toml (configured with extension paths)
    CLI-->>User: Exit code 0 + Success summary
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

### 5. Adding a New OCFL Object (`gocfl add`)

To ingest a new digital object with ID `urn:example:obj-123` containing files from `/tmp/sample-data`:

```bash
gocfl add /data/archive/my-storage-root /tmp/sample-data \
  -i "urn:example:obj-123" \
  -m "Initial ingest of research dataset" \
  -u "Jane Doe" \
  -a "mailto:jane.doe@unibas.ch"
```

---

### 6. Adding an Object with Fixity Checksums and Deduplication

```bash
gocfl add /data/archive/my-storage-root /tmp/sample-data \
  -i "urn:example:obj-124" \
  -m "Ingest with secondary fixity hashes" \
  -u "Archivist" \
  -a "mailto:archivist@unibas.ch" \
  -f "sha256,md5" \
  --deduplicate
```

---

### 7. Initializing User Configuration & Extension Templates (`gocfl initconfig`)

To create a default user configuration in `~/gocfl` with extracted extension templates and helper scripts:

```bash
gocfl initconfig
```

**Console Output:**
```text
Initialized GOCFL configuration:
  Config Folder:        /home/user/gocfl
  TOML Configuration:   /home/user/gocfl/gocfl.toml (written)
  Extension Templates:  13 templates extracted to /home/user/gocfl/extensions
  Script Templates:     4 scripts extracted to /home/user/gocfl/scripts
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
