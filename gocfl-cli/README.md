# gocfl-cli

Command line interface for `gocfl-java` built with [Picocli](https://picocli.info/) and Java 21+.

---

## Overview

`gocfl-cli` provides a terminal client for creating, modifying, extracting, and validating Oxford Common File Layout (OCFL) repositories, storage roots, and objects.

- **Picocli 4.x Architecture:** Type-safe commands, subcommands, ANSI color output, persistent global root flags (`ScopeType.INHERIT`), and automatic `--help` and `--version` generation.
- **TOML Configuration Parity:** Reads embedded `default.toml` and merges standard or custom `gocfl.toml` files with Go `gocfl` compatibility, including Go-style `%VAR%` environment expansion (`VfsConfig.resolveEnv`) for `[s3]`, `[aes]`, and `[vfs]`.
- **Virtual FileSystem (`[vfs]` via `filesystem-config:0.0.3`):** Supports `os`, `s3`, `sftp`, `web`, `memory`, and `zipasfolder` mounts via `vfs:/` and `vfs://` URIs across all commands.
- **Amazon S3 & S3-Compatible Cloud Storage:** Native support for AWS S3, MinIO, Ceph, and LocalStack via `filesystem-s3` (`S3FileSystem`, `s3://` and `s3x://` URIs).
- **Hybrid Cross-Filesystem Workflows:** Transparently ingest local files directly into S3 or VFS storage roots without disk staging.
- **Java 21+ & `filesystem-java` Native:** Built on `ReadOnlyFileSystem` / `WritableFileSystem` (`filesystem-core`, `filesystem-s3`, `filesystem-config`) and Java 21 virtual threads.
- **Full OCFL Specification Support:** Compatible with OCFL 1.0 and 1.1 (with prepared experimental fragments for 2.0).

---

## Building and Running

### Build JAR

```bash
# Build the entire multi-module project including gocfl-cli
./mvnw clean package
```

### Run with Run Scripts (PowerShell / Bash)

```powershell
# PowerShell (Windows / Cross-platform)
.\gocfl-cli\run-cli.ps1 init /path/to/my-storage-root
# or from inside gocfl-cli directory:
.\run-cli.ps1 init /path/to/my-storage-root
```

```bash
# Bash (Linux / macOS / WSL / Git Bash)
./gocfl-cli/run-cli.sh init /path/to/my-storage-root
# or from inside gocfl-cli directory:
./run-cli.sh init /path/to/my-storage-root
```

### Run with Maven Wrapper

```bash
./mvnw -pl :gocfl-cli compile exec:java -Dexec.args="init /path/to/my-storage-root"
```

### Run Executable JAR

```bash
java -jar gocfl-cli/target/gocfl-cli-1.0.0-SNAPSHOT.jar init /path/to/my-storage-root
```

---

## Amazon S3 & Cloud Storage Configuration

`gocfl-cli` seamlessly handles both local paths (`/path/to/repo`, `C:\ocfl\repo`) and S3 URIs (`s3://bucket/path`, `s3x://endpoint/bucket/path`).

### Specifying S3 Credentials & Endpoints

S3 credentials and custom endpoints (e.g. MinIO or LocalStack) can be provided in four ways:

1. **In `gocfl.toml`:**
   ```toml
   [s3]
   endpoint = "http://localhost:9000"       # optional custom endpoint (MinIO/LocalStack)
   region = "eu-central-1"                  # AWS/S3 region
   accesskeyid = "AKIAIOSFODNN7EXAMPLE"     # Access Key ID
   accesskey = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY" # Secret Access Key
   ```

2. **Via CLI Flags:**
   ```bash
   gocfl init s3://my-bucket/ocfl-root \
     --s3-endpoint http://localhost:9000 \
     --s3-region eu-central-1 \
     --s3-access-key-id minioadmin \
     --s3-secret-access-key minioadmin
   ```

3. **Standard AWS Environment Variables & Credential Chain:**
   ```bash
   export AWS_ACCESS_KEY_ID="your-access-key"
   export AWS_SECRET_ACCESS_KEY="your-secret-key"
   export AWS_REGION="eu-central-1"
   # Or using ~/.aws/credentials and IAM instance profiles
   ```

4. **Inline S3x URIs:**
   ```bash
   gocfl init s3x://minioadmin:minioadmin@localhost:9000/my-bucket/ocfl-root
   ```

---

## Global Root Flags

These persistent flags are defined on `GocflCli` and apply to all subcommands:

| Flag | Alias | Description |
| :--- | :--- | :--- |
| `--config <file>` | `-c` | Path to TOML configuration file (default: auto-discover / embedded). |
| `--error-config <file>` | | Error config file path (parsed into `GocflConfig`). |
| `--log-file <file>` | | Log output file (applied to `slf4j-simple`). |
| `--log-level <level>` | | Log level (`CRITICAL`, `ERROR`, `WARNING`/`WARN`, `NOTICE`/`INFO`, `DEBUG`, `TRACE`). |
| `--s3-endpoint <url>` | | S3 endpoint URL override. |
| `--s3-region <region>` | | AWS / S3 region. |
| `--s3-access-key-id <key>` | `--s3-key` | AWS / S3 access key ID. |
| `--s3-secret-access-key <secret>` | `--s3-secret` | AWS / S3 secret access key. |
| `--autoconfig` | | Enable automatic configuration flag (parsed into `GocflConfig`). |
| `--lazy-extension-config` | | Disable strict extension config validation and allow lazy mode. |

---

## Commands & Documentation

| Command | Description | Documentation | Status |
| :--- | :--- | :--- | :--- |
| **`init`** | Initializes an empty OCFL storage root (`0=ocfl_1.x`) | 📖 [`docs/init.md`](docs/init.md) | ✅ Available |
| **`add`** | Adds a new object to an existing OCFL storage root (`v1`) | 📖 [`docs/add.md`](docs/add.md) | ✅ Available |
| **`create`** | Initializes an OCFL storage root and creates the initial object version | 📖 [`docs/create.md`](docs/create.md) | ✅ Available |
| **`update`** | Commits a new version to an existing OCFL object (`v2`, `v3`, ...) | 📖 [`docs/update.md`](docs/update.md) | ✅ Available |
| **`extract`** | Exports an object version to a target folder | 📖 [`docs/extract.md`](docs/extract.md) | ✅ Available |
| **`extractmeta`** | Extracts object metadata as JSON or human-readable output (supports `--obfuscate`) | 📖 [`docs/extractmeta.md`](docs/extractmeta.md) | ✅ Available |
| **`validate`** | Validates an OCFL storage root or object against the specification | 📖 [`docs/validate.md`](docs/validate.md) | ✅ Available |
| **`stat`** *(alias: `info`)* | Displays structured storage root, object, version, and extension statistics | 📖 [`docs/stat.md`](docs/stat.md) | ✅ Available |
| **`display`** | Launches a local web UI to inspect OCFL storage roots and objects | *(see `docs/cli.md`)* | ✅ Available |
| **`test`** *(alias: `fixtures`)* | Checks `gocfl` against OCFL test fixtures (folder, `.zip`, HTTP(S) `.zip` URL, `s3://`, `vfs:/`) and writes Markdown reports | 📖 [`docs/test.md`](docs/test.md) | ✅ Available |
| **`initconfig`** | Initializes user configuration and extracts extension templates | 📖 [`docs/initconfig.md`](docs/initconfig.md) | ✅ Available |
| **`version`** | Prints build info, VCS metadata, and direct Maven dependencies | 📖 [`docs/version.md`](docs/version.md) | ✅ Available |

---

## Testing & Fixture Verification

```powershell
# Run targeted gocfl-cli unit & E2E VFS/feature tests
.\mvnw.cmd -pl gocfl-core,gocfl-extensions,gocfl-cli test -Dtest=ConfigLoaderTest,CliPathResolverTest,NewCliFeaturesTest,UpdateCommandTest,ValidateCommandTest,TestCommandTest,InitConfigCommandTest,VersionCommandTest,VersionProviderTest

# Run official OCFL fixtures directly from GitHub ZIP (recommended on Windows to avoid CRLF issues)
.\gocfl-cli\run-cli.ps1 --log-level ERROR test https://github.com/OCFL/fixtures/archive/refs/tags/1.1.1.zip --report-md docs/tests/fixture-test-report.md
```

Latest live fixture test report: [**`docs/tests/fixture-test-report.md`**](../docs/tests/fixture-test-report.md) (**168 passed, 0 failed, 0 skipped** — code-exact `E`/`W` diagnostic checks and 16 content tests against OCFL `1.1.1.zip`).

---

## Detailed Documentation & Configuration

- ⚙️ **TOML Configuration Reference:** [**`docs/config.md`**](docs/config.md) — Comprehensive guide to `gocfl.toml`, `[vfs]`, `%VAR%` expansion, options, search paths, and S3 credentials.
- 📖 **Architecture & Reference Guide:** [**`docs/cli.md`**](docs/cli.md) — Architectural overview, global flags, VFS workflows, and testing guide.
- 🧪 **OCFL Fixture Test Report:** [**`../docs/tests/fixture-test-report.md`**](../docs/tests/fixture-test-report.md) — Current live run against the official OCFL 1.0 & 1.1 fixture archive.
