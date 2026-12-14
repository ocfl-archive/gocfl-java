# `gocfl validate` (alias: `check`) — OCFL Validation

The `validate` command (and its alias `check`) validates an entire OCFL storage root or a specific OCFL object against the OCFL Specification (versions 1.0 and 1.1).

---

## Synopsis

```bash
gocfl validate [OPTIONS] <storage-root>
gocfl check [OPTIONS] <storage-root>
```

```text
Usage: gocfl validate [-hqV] [-c=<file>] [-i=<objectId>] [-p=<objectPath>]
                      [--default-object-extensions=<folder>]
                      [--default-storageroot-extensions=<folder>]
                      [--s3-endpoint=<url>] [--s3-region=<region>]
                      [--s3-access-key-id=<key>] [--s3-secret-access-key=<secret>]
                      <storage-root>
```

---

## Description

`gocfl validate` performs deep semantic and cryptographic validation:

### Storage Root Validation (when no `-i` or `-p` is specified)
- Checks the presence and validity of the Namaste type marker (`0=ocfl_1.x`).
- Validates the OCFL specification documentation file.
- Checks layout extensions (`ocfl_layout.json`).
- Iterates through all OCFL objects found in the storage hierarchy and validates each one.

### Object Validation (when `-i <objectId>` or `-p <objectPath>` is specified)
- Checks the object Namaste declaration (`0=ocfl_object_1.x`).
- Verifies the `inventory.json` against JSON schema rules.
- Validates that `inventory.json.<digest>` matches the cryptographic hash of `inventory.json`.
- Validates the version sequence (`v1`, `v2`, ..., `vN`) without gaps or invalid zero-padding.
- Validates the forward-delta state mappings for each version.
- Re-calculates and verifies cryptographic digests (e.g. SHA-512) for all physical payload files against the manifest.
- Validates optional fixity block digests (e.g. MD5, SHA-256).
- Checks for unreferenced files or orphan files in `content/` directories.

---

## Parameters & Options

### Positional Parameters

| Parameter | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `<storage-root>` | String | **Yes** | Path or S3 URI to the OCFL storage root. |

### Command Options

| Option | Alias | Default | TOML Key (`[Validate]`) | Description |
| :--- | :--- | :--- | :--- | :--- |
| `-i, --object-id=<id>` | | *(none)* | `ObjectID` | Object ID to validate (if only checking a single object). |
| `-p, --object-path=<path>` | | *(none)* | `ObjectPath` | Object relative path to validate (if only checking a single object). |
| `--default-storageroot-extensions=<folder>` | | *(none)* | `DefaultStorageRootExtensions` | Storage root extension configurations. |
| `--default-object-extensions=<folder>` | | *(none)* | `DefaultObjectExtensions` | Object extension configurations. |
| `-c, --config=<file>` | | *(standard)* | *(CLI flag)* | Path to custom `gocfl.toml` configuration file. |
| `-q, --quiet` | | `false` | | Suppress informational output (only print errors/warnings). |
| `-h, --help` | | | | Display help message and exit. |

### S3 & Cloud Storage Options

| Option | Alias | TOML Key (`[S3]`) | Description |
| :--- | :--- | :--- | :--- |
| `--s3-endpoint=<url>` | | `endpoint` | Custom S3 endpoint URL (e.g. `http://localhost:9000`). |
| `--s3-region=<region>` | | `region` | AWS/S3 region identifier (e.g. `eu-central-1`). |
| `--s3-access-key-id=<key>` | `--s3-key` | `accessKeyId` | S3 Access Key ID. |
| `--s3-secret-access-key=<secret>` | `--s3-secret` | `accessKey` | S3 Secret Access Key. |

---

## TOML Configuration

Default settings for `validate` can be configured under `[Validate]` in `gocfl.toml`:

```toml
[Validate]
ObjectID = "urn:dataset:2026-001"

[S3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accessKeyId = "minioadmin"
accessKey = "minioadmin"
```

---

## Examples

### 1. Validate Entire Storage Root

```bash
gocfl validate /var/data/ocfl-storage
```

**Example Output:**
```text
Validating OCFL Storage Root at: /var/data/ocfl-storage
✓ Storage Root Namaste marker valid (OCFL 1.1)
✓ Storage Root layout extension valid
✓ Validating object 'urn:dataset:2026-001' at path 'pairtree/ur/n:/da/ta/se/t:/20/26/-0/01' (v1..v2) -> VALID
✓ Validating object 'urn:dataset:2026-002' at path 'pairtree/ur/n:/da/ta/se/t:/20/26/-0/02' (v1) -> VALID
Validation completed: 2 objects checked, 0 errors, 0 warnings.
```

### 2. Validate Single Object by ID

```bash
gocfl validate /var/data/ocfl-storage -i "urn:dataset:2026-001"
```

### 3. Validate Single Object by Relative Path

```bash
gocfl validate /var/data/ocfl-storage -p "pairtree/ob/j1/obj1"
```

### 4. Validate in S3 Cloud Storage

```bash
gocfl validate s3://my-ocfl-bucket/repository \
  --s3-endpoint http://localhost:9000 \
  --s3-access-key-id minioadmin \
  --s3-secret-access-key minioadmin
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| `0` | Success. All validated components are 100% compliant with the OCFL specification. |
| `1` | Validation failed (e.g. checksum mismatch, missing inventory, broken version sequence, corrupt files). |

---

## See Also

- [CLI Overview](cli.md)
- [`gocfl init`](init.md) — Initialize a storage root
- [`gocfl add`](add.md) — Create and ingest new objects
- [`gocfl update`](update.md) — Add new versions to existing objects
- [Configuration Reference](config.md)
