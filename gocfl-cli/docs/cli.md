# GOCFL Command Line Interface (CLI)

The `gocfl-cli` module provides a modern, fast, and feature-rich command-line application for managing **Oxford Common File Layout (OCFL)** repositories, objects, and extensions. Built on top of **Picocli 4.x** and **Java 21+**, it offers full parity with the original Go `gocfl-cli` while taking advantage of modern Java virtual threads, `filesystem-java` virtual filesystems (`LocalFileSystem`, `S3FileSystem`), and type-safe extensibility.

---

## Architecture & Command Structure

The CLI is structured hierarchically using Picocli subcommands, delegating all domain logic to `gocfl-core`, `gocfl-utils`, and `gocfl-extensions`.

```mermaid
graph TD
    CLI["gocfl (GocflCli)<br/>--config, --log-level, --log-file, --s3-*, --autoconfig, --lazy-extension-config"]
    
    INIT["init (InitCommand)<br/>Initializes an empty OCFL storage root"]
    ADD["add (AddCommand)<br/>Adds new object to existing storage root"]
    CREATE["create (CreateCommand)<br/>Initializes storage root & ingests object"]
    UPD["update (UpdateCommand)<br/>Updates object version"]
    VAL["validate (ValidateCommand)<br/>Validates storage root or object"]
    INITCONF["initconfig (InitConfigCommand)<br/>Extracts user config & extension templates"]
    EXTR["extract (ExtractCommand)<br/>Extracts object version"]
    EXTRMETA["extractmeta (ExtractMetaCommand)<br/>Extracts metadata (JSON/human, --obfuscate)"]
    STAT["stat / info (StatCommand)<br/>Displays OCFL statistics"]
    DISPLAY["display (DisplayCommand)<br/>Web UI inspector"]
    TEST["test / fixtures (TestCommand)<br/>Runs OCFL fixture suites & Markdown reports"]
    VERSION["version (VersionCommand)<br/>Prints build info & direct dependencies"]
    
    CLI --> INIT
    CLI --> ADD
    CLI --> CREATE
    CLI --> UPD
    CLI --> VAL
    CLI --> INITCONF
    CLI --> EXTR
    CLI --> EXTRMETA
    CLI --> STAT
    CLI --> DISPLAY
    CLI --> TEST
    CLI --> VERSION
    
    INIT --> SUPPORT["CliCommandSupport & CliPathResolver<br/>(VFS, S3, Local, %VAR% expansion)"]
    ADD --> SUPPORT
    CREATE --> SUPPORT
    UPD --> SUPPORT
    VAL --> SUPPORT
    EXTR --> SUPPORT
    EXTRMETA --> SUPPORT
    STAT --> SUPPORT
    TEST --> SUPPORT
    SUPPORT --> FACADE["org.objectspace.gocfl.ocfl.Ocfl"]
    SUPPORT --> EXT["org.objectspace.gocfl.extensions.GocflExtensions"]
    INITCONF --> REG["ExtensionFactory.getRegisteredExtensions<br/>(DefaultConfigProvider / InitializableConfig / Autoconfigurable)"]
    VERSION --> BUILDINFO["org.objectspace.gocfl.cli.BuildInfo"]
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
defaultarea = "content"
lazyextensionconfig = false

[log]
level = "INFO"

[init]
ocflversion = "1.1"
digest = "sha512"

[add]
message = "Initial commit"
fixity = ["sha256", "sha1", "md5"]
digest = "sha512"
deduplicate = false

[add.user]
name = "Jürgen Enge"
address = "mailto:juergen@info-age.net"

[update]
message = "Update object"
deduplicate = true
echo = true

[update.user]
name = "Jürgen Enge"
address = "mailto:juergen@info-age.net"
```

---

## Dynamic Extension CLI Parameters & Validation

`gocfl-cli` features dynamic extension parameter registration. During CLI startup, each registered extension declares its supported commands and external parameters through the `ExternalParam` SPI (`Extension.getExternalParams()`). `gocfl-cli` automatically hooks these parameters as command-line options into the respective Picocli subcommands (`create`, `add`, `update`, `extract`).

### Available Dynamic Extension Options

| Option Flag | Applies To Subcommands | TOML Mapping (`gocfl.toml`) | Description |
| :--- | :--- | :--- | :--- |
| `--ext-NNNN-metafile-source=<url\|path>` | `create`, `add`, `update` | `[extension.NNNN-metafile] source` | Source URL or file path for metadata file. Supports `$ID` placeholder. **Required** when `NNNN-metafile` is enabled. |
| `--ext-NNNN-metafile-target=<folder>` | `extract` | `[extension.NNNN-metafile] target` | Destination folder for extracted metadata files. |
| `--ext-NNNN-mets-descriptive-metadata=<ref>` | `create`, `add`, `update` | `[extension.NNNN-mets] descriptive-metadata` | Reference to archived descriptive metadata (e.g. `ead:metadata:ead.xml`). |
| `--ext-NNNN-timestamp-tsa=<url>` | `create`, `add`, `update` | `[extension.NNNN-timestamp] tsa` | Time Stamping Authority service URL for RFC 3161 timestamps. |
| `--ext-NNNN-content-subpath-area=<area>` | `create`, `add`, `update` | `[extension.NNNN-content-subpath] area` | Subpath area for object files (default: `content`). |

### Parameter Precedence & Resolution Order

Extension parameters are resolved in three stages:

```mermaid
graph TD
    CLI["1. CLI Flag<br/>(--ext-NNNN-metafile-source)"] --> RES["Resolved Effective Value"]
    TOML["2. TOML File<br/>([extension.NNNN-metafile] source)"] --> RES
    DEF["3. Default Value<br/>(Declared in ExternalParam)"] --> RES
```

1. **Explicit CLI Flag:** Overrides any TOML setting (e.g. `--ext-NNNN-metafile-source "D:/aiptest0/info.json"`).
2. **Custom or Global TOML Configuration:** Defined in `gocfl.toml` under `[extension.<extension-name>]`.
3. **Default Value:** Pre-configured default defined by the extension.

### Validation & Error Handling

To protect archive integrity and prevent uncommitted or missing metadata, active extensions validate their required parameters before object operations start:

* **Missing Required Parameter:** If an object uses the `NNNN-metafile` extension and neither `--ext-NNNN-metafile-source` nor `[extension.NNNN-metafile].source` is provided, the command fails immediately with:
  ```text
  Error: Extension NNNN-metafile: required parameter 'source' is missing. Please provide it via '--ext-NNNN-metafile-source' or in configuration file under [extension.NNNN-metafile] source
  ```
* **Source Not Found:** If a configured metadata file or URL does not exist or cannot be fetched, execution stops before any files are written to the storage root.

---

## Amazon S3 & Cloud Storage Integration

`gocfl-cli` natively supports Amazon S3 and S3-compatible cloud object storage (such as MinIO, Ceph, and LocalStack) alongside local storage via `filesystem-s3` (`org.objectspace.filesystem.s3.S3FileSystem`, AWS SDK v2).

```mermaid
graph LR
    User["CLI-Benutzer"] -->|s3://bucket/root oder /local/dir| Cli["gocfl-cli (InitCommand, AddCommand)"]
    Cli -->|Pfad-String & S3Config| Resolver["CliPathResolver"]
    Resolver -->|lokaler Pfad / Windows Laufwerk| LocalFS["LocalFileSystem (filesystem-core)"]
    Resolver -->|s3:// oder s3x:// URI| S3FS["S3FileSystem (filesystem-s3)"]
    LocalFS -->|ReadOnlyFileSystem / WritableFileSystem| Core["gocfl-core (Ocfl, StorageRoot, OcflObject)"]
    S3FS -->|ReadOnlyFileSystem / WritableFileSystem| Core
```

### Supported Path Schemes

`CliPathResolver` transparently detects and resolves all path types:

- **Local File System Paths:** Regular directory paths on Unix/Linux/macOS (`/var/data/ocfl-repo`, `./repo`) and Windows (`C:\ocfl\repo`, `D:/data/repo`). Windows drive letters (`C:`, `D:`) are correctly identified as local paths without scheme.
- **File URIs:** `file:///var/data/ocfl-repo`, `file:/C:/ocfl/repo`.
- **AWS S3 URIs:** `s3://bucket-name/storage-root`.
- **Custom S3 / S3x URIs:** `s3x://endpoint/bucket/path` or `s3x://[accessKeyId:secretAccessKey@]endpoint/bucket/path`.

---

### S3 Credentials & Configuration Options

S3 endpoints, authentication keys, and region parameters can be provided via four flexible mechanisms:

#### 1. Configuration File (`gocfl.toml`)

In `gocfl.toml` (in `~/gocfl/gocfl.toml`, current directory, or via `--config`):

```toml
[s3]
endpoint = "http://localhost:9000"       # Custom S3 endpoint (e.g. MinIO, LocalStack)
region = "eu-central-1"                  # S3 Region
accesskeyid = "AKIAIOSFODNN7EXAMPLE"     # Access Key ID
accesskey = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY" # Secret Access Key
```

#### 2. CLI Options

All commands accepting paths (`init`, `add`) support direct S3 flags:

| Option | Alias | Description | Example |
| :--- | :--- | :--- | :--- |
| `--s3-endpoint` | | Custom endpoint URL for MinIO/LocalStack | `--s3-endpoint http://localhost:9000` |
| `--s3-region` | | AWS / S3 region identifier | `--s3-region eu-central-1` |
| `--s3-access-key-id` | `--s3-key` | AWS Access Key ID | `--s3-access-key-id AKIAIOSFODNN7EXAMPLE` |
| `--s3-secret-access-key` | `--s3-secret` | AWS Secret Access Key | `--s3-secret-access-key secret123` |

#### 3. Standard AWS Credential Chain

If no explicit keys are provided in `gocfl.toml` or CLI options, the standard AWS SDK credential provider chain is used:
- Environment variables: `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`
- AWS credentials file: `~/.aws/credentials` and `~/.aws/config`
- IAM instance profile / container credentials (in EC2, ECS, or EKS)

#### 4. Inline S3x URIs

Credentials and endpoints can also be supplied directly inside the URI:

```bash
gocfl init s3x://minioadmin:minioadmin@localhost:9000/my-bucket/ocfl-root
```

---

### Hybrid Cross-Filesystem Workflows

Because `gocfl-core` operates exclusively on `ReadOnlyFileSystem` and `WritableFileSystem` (`filesystem-java`), commands can seamlessly combine local and cloud filesystems:

```bash
# 1. Initialize an OCFL storage root directly in an S3 bucket
gocfl init s3://my-ocfl-bucket/repository --s3-region eu-central-1

# 2. Ingest local files directly into the S3 storage root (streaming, no intermediate disk cache)
gocfl add s3://my-ocfl-bucket/repository /data/dataset-2026 -i "urn:dataset:2026-01" \
  -m "Initial ingest of 2026 research dataset" \
  -u "Researcher Name" -a "mailto:researcher@unibas.ch"
```

---

## Command Reference & Dedicated Guides

For detailed options, examples, and technical descriptions of each command, see the dedicated documentation files:

| Command | Summary | Dedicated Guide |
| :--- | :--- | :--- |
| **`init`** | Initializes an empty OCFL storage root | 📖 [**`docs/init.md`**](init.md) |
| **`add`** | Adds a new object (`v1`) to an existing storage root | 📖 [**`docs/add.md`**](add.md) |
| **`create`** | Initializes a storage root and ingests an initial object | 📖 [**`docs/create.md`**](create.md) |
| **`update`** | Commits a new version (`v2`, `v3`, ...) to an existing object | 📖 [**`docs/update.md`**](update.md) |
| **`extract`** | Exports an object version or payload to a target directory | 📖 [**`docs/extract.md`**](extract.md) |
| **`validate`** | Validates an OCFL storage root or object (alias: `check`) | 📖 [**`docs/validate.md`**](validate.md) |
| **`initconfig`** | Initializes user configuration and extracts extension templates | 📖 [**`docs/initconfig.md`**](initconfig.md) |
| **`version`** | Prints version details, VCS metadata, and direct Maven dependencies | 📖 [**`docs/version.md`**](version.md) |
| **`config`** | Full TOML configuration guide (`gocfl.toml`) | ⚙️ [**`docs/config.md`**](config.md) |

---

## Available Commands

### 1. `init` — Initialize Storage Root

Initializes an empty OCFL storage root at the target path, writing the standard Namaste marker (e.g. `0=ocfl_1.1`), the embedded OCFL specification file (`ocfl_spec_1.1.md`), and optional storage layout extension configurations.

#### Syntax & Options

```text
Usage: gocfl init [-hqV] [-d=<digest>] [--no-compress] [-v=<ocflVersion>]
                  [--default-storageroot-extensions=<folder>]
                  [--s3-endpoint=<url>] [--s3-region=<region>]
                  [--s3-access-key-id=<key>] [--s3-secret-access-key=<secret>]
                  <path>

Initializes an empty OCFL storage root structure (local path or s3:// URI)

Parameters:
      <path>                 Path or S3 URI to the OCFL storage root directory

Options:
  -c, --config=<file>        Path to TOML configuration file
  -d, --digest=<digest>      Digest algorithm for OCFL checksums (sha512, sha256,
                               blake2b-512; default: sha512)
      --default-storageroot-extensions=<folder>
                             Folder with initial extension configurations for new
                               OCFL Storage Root
  -h, --help                 Show this help message and exit.
      --no-compress          Do not compress data in zip file (when creating
                               archive storage roots)
  -q, --quiet                Suppress informative console output
      --s3-access-key-id, --s3-key=<key>
                             AWS / S3 Access Key ID
      --s3-endpoint=<url>    S3 Endpoint URL override (e.g. http://localhost:9000)
      --s3-region=<region>   AWS / S3 Region (e.g. us-east-1, eu-central-1)
      --s3-secret-access-key, --s3-secret=<secret>
                             AWS / S3 Secret Access Key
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
                 [--default-object-extensions=<folder>]
                 [--s3-endpoint=<url>] [--s3-region=<region>]
                 [--s3-access-key-id=<key>] [--s3-secret-access-key=<secret>]
                 <storage-root> <source-path>

Adds a new object to an existing OCFL storage root (local path or s3:// URI)

Parameters:
      <storage-root>         Path or S3 URI to the OCFL storage root directory
      <source-path>          Path or S3 URI to the source folder containing files to add

Options:
  -a, --user-address=<address>
                             User address (email or URI) for the new object version
  -c, --config=<file>        Path to TOML configuration file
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
      --s3-access-key-id, --s3-key=<key>
                             AWS / S3 Access Key ID
      --s3-endpoint=<url>    S3 Endpoint URL override (e.g. http://localhost:9000)
      --s3-region=<region>   AWS / S3 Region (e.g. us-east-1, eu-central-1)
      --s3-secret-access-key, --s3-secret=<secret>
                             AWS / S3 Secret Access Key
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
    participant FS as WritableFileSystem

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
Usage: gocfl initconfig [-fhq] [--extension-folder=<folder>] [--extensions]
                        [--fullconfig] [--object-extensions=<ext>[,<ext>...]]
                        [--script-folder=<folder>] [--scripts]
                        [--storageroot-extensions=<ext>[,<ext>...]]
                        [-t=<file>] [<config-folder>]

Initializes GOCFL user configuration and extracts extension templates

Parameters:
      [<config-folder>]      Target configuration folder (interactive prompt if omitted and unset in config)

Options:
      --extension-folder=<folder>
                             Subfolder for extension templates (default: extensions)
      --extensions           Extract extension templates (default: true)
  -f, --force                Overwrite existing configuration and template files
      --fullconfig           Store all configuration options instead of minimal configuration (Jackson TomlMapper)
  -h, --help                 Show this help message and exit.
      --object-extensions=<ext>
                             Comma-separated list of object default extensions to extract ('*' for all)
  -q, --quiet                Suppress informative console output
      --script-folder=<folder>
                             Subfolder for extension scripts (default: scripts)
      --scripts              Extract extension scripts (default: true)
      --storageroot-extensions=<ext>
                             Comma-separated list of storage root default extensions to extract ('*' for all)
  -t, --toml=<file>          Name of TOML config file (default: gocfl.toml)
```

#### `initconfig` Lifecycle & Data Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant CLI as GocflCli / InitConfigCommand
    participant Factory as ExtensionFactory
    participant Ext as Registered Extensions
    participant FS as Local Filesystem

    User->>CLI: gocfl initconfig ~/gocfl
    CLI->>FS: Resolve target folder (or prompt interactively) & create if missing
    CLI->>Factory: getRegisteredExtensions(logger)
    opt Extract extension templates (default: true)
        CLI->>Ext: DefaultConfigProvider (filtered by --storageroot-extensions / --object-extensions)
        Ext->>FS: Write extensions/storageroot/ and extensions/object/ defaults
    end
    opt Extract script templates (default: true)
        CLI->>Ext: InitializableConfig.initConfig(scriptFolder, logger)
        Ext->>FS: Write helper scripts (pdf2thumb, video2thumb) & return ConfigNotice[]
    end
    CLI->>Ext: Autoconfigurable.autoconfig(logger)
    CLI->>FS: Write gocfl.toml (minimal + commented autoconfig keys, or fullconfig via TomlMapper)
    CLI-->>User: Exit code 0 + ConfigNotice diagnostics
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
    participant FS as WritableFileSystem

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
import org.objectspace.gocfl.cli.GocflCli;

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
| **`0`** | **Success:** Command completed without errors. |
| **`1`** | **Execution Error:** Invalid version, unsupported digest algorithm, failed validation/fixture test, filesystem permission issue, or I/O error. |
| **`2`** | **Usage Error:** Picocli parameter parsing failure (e.g. unknown option or missing required parameter). |

---

## Testing & Verification Suite

### Automated Unit & Feature Tests (`gocfl-cli/src/test`)

| Test Class | Scope |
| :--- | :--- |
| `ConfigLoaderTest` | Default TOML loading, custom overrides, `%VAR%` environment expansion, `[vfs]` TOML entry parsing. |
| `CliPathResolverTest` | Local paths, Windows drive paths, `file://`, `s3://`, `s3x://`, and `vfs:/` / `vfs://` URI resolution. |
| `NewCliFeaturesTest` | End-to-end `create` → `validate` → `info`/`stat` → `extractmeta` (including `--obfuscate`) over `vfs:/` plus `test` with Markdown report output. |
| `InitCommandTest`, `AddCommandTest`, `CreateCommandTest`, `UpdateCommandTest`, `ExtractCommandTest`, `ValidateCommandTest`, `DisplayCommandTest`, `TestCommandTest`, `InitConfigCommandTest`, `VersionCommandTest`, `VersionProviderTest` | Per-command option handling, configuration precedence, and lifecycle checks. |
| `AipRunCliIntegrationTest`, `OcflReferenceLibraryInteroperabilityTest` | Long-running integration and cross-implementation interoperability tests. |

```powershell
# Run fast unit and CLI feature tests
.\mvnw.cmd -pl gocfl-core,gocfl-extensions,gocfl-cli test -Dtest=ConfigLoaderTest,CliPathResolverTest,NewCliFeaturesTest,UpdateCommandTest,ValidateCommandTest,TestCommandTest,InitConfigCommandTest,VersionCommandTest,VersionProviderTest
```

### Live OCFL Fixture Testing (`gocfl test`)

`gocfl test` (alias `fixtures`) accepts local directories, local `.zip` archives, HTTP(S) `.zip` URLs (including GitHub archive wrapper folders like `fixtures-1.1.1/`), `s3://`, and `vfs:/` URIs. On Windows, downloading directly via the GitHub `.zip` URL avoids `core.autocrlf=true` checksum mismatches:

```powershell
.\gocfl-cli\run-cli.ps1 --log-level ERROR test https://github.com/OCFL/fixtures/archive/refs/tags/1.1.1.zip --report-md docs/tests/fixture-test-report.md
```

See [**`docs/test.md`**](test.md) and the live report [**`../../docs/tests/fixture-test-report.md`**](../../docs/tests/fixture-test-report.md) (**168 passed, 0 failed, 0 skipped** — including code-exact `E`/`W` diagnostic checks and 16 content tests against OCFL `1.1.1.zip`).
