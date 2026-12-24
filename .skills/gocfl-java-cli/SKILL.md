---
name: gocfl-java-cli
description: Guide for building, configuring, and running gocfl-cli commands (init, add, create, update, extract, validate, initconfig, display) including TOML config, S3 via filesystem-s3 (S3FileSystem), CliPathResolver, and dynamic extension flags.
---

# GOCFL Java CLI Guide

`gocfl-cli` is the Picocli 4.x command-line client for `gocfl-java`. It uses `filesystem-core` (`LocalFileSystem`) and `filesystem-s3` (`S3FileSystem`, AWS SDK v2) via `CliPathResolver` — replacing the legacy `aws-java-nio-spi-for-s3` provider.

---

## 1. Build & Run

```powershell
# Build & install all modules
.\mvnw.cmd install -DskipTests

# Run CLI via JAR
java -jar gocfl-cli\target\gocfl-cli-1.0.0-SNAPSHOT.jar --help

# Run via helper script
.\gocfl-cli\run-cli.ps1 init C:\path\to\storage-root
```

---

## 2. Path Resolution & S3 Backends (`CliPathResolver`)

- **Local paths** (`/var/data/repo`, `C:\ocfl\repo`, `file:///...`) → `LocalFileSystem` (wrapped via `FileSystemUtils.openLocal` / `openLocalReadOnly`).
- **S3 URIs** (`s3://bucket/prefix`, `s3x://[key:secret@]endpoint/bucket/prefix`) → `S3FileSystem` (`org.objectspace.filesystem.s3.S3FileSystem`).
- **Hybrid workflows**: Local source directories can be ingested directly into S3 storage roots (`gocfl add s3://bucket/repo ./local-data -i ...`).

S3 configuration precedence:
1. CLI flags (`--s3-endpoint`, `--s3-region`, `--s3-access-key-id`, `--s3-secret-access-key`).
2. Inline `s3x://` URI credentials/endpoint.
3. `gocfl.toml` `[s3]` section.
4. Standard AWS credential chain (`AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`, `~/.aws/credentials`, IAM roles).

---

## 3. Commands

| Command | Purpose |
| --- | --- |
| `init` | Initialize an empty OCFL storage root (`0=ocfl_1.x`) |
| `add` | Add a new object (`v1`) to an existing storage root |
| `create` | Initialize storage root and ingest initial object |
| `update` | Commit a new version (`v2`, `v3`, ...) |
| `extract` | Extract an object version to a target directory |
| `validate` | Validate storage root or object (alias: `check`) |
| `initconfig` | Write default `gocfl.toml` and extension templates |
| `display` | Launch local web viewer for an OCFL object |

---

## 4. TOML Configuration & Dynamic Extension Flags

Search order: CLI flags → `-c/--config <file>` → `~/gocfl/gocfl.toml` → `/etc/gocfl.toml` → `/opt/gocfl/gocfl.toml` → embedded `default.toml`.

Extension `ExternalParam` entries are exposed automatically as `--ext-<extensionName>-<param>` and map to `[extension.<extensionName>] <param> = "..."` in `gocfl.toml`.

See `gocfl-cli/README.md`, `gocfl-cli/docs/cli.md`, and `gocfl-cli/docs/config.md` for full details.
