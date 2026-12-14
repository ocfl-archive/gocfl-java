# `gocfl init` — Storage Root Initialization

The `init` command initializes an empty Oxford Common File Layout (OCFL) storage root directory structure at a specified local path or S3 bucket URI.

---

## Synopsis

```bash
gocfl init [OPTIONS] <storage-root>
```

```text
Usage: gocfl init [-hqV] [-c=<file>] [-d=<digest>] [-v=<ocflVersion>]
                  [--no-compress]
                  [--default-storageroot-extensions=<folder>]
                  [--s3-endpoint=<url>] [--s3-region=<region>]
                  [--s3-access-key-id=<key>] [--s3-secret-access-key=<secret>]
                  <storage-root>
```

---

## Description

`gocfl init` prepares a directory or an S3 bucket to act as an OCFL Storage Root by:
1. Creating the Namaste declaration file (e.g. `0=ocfl_1.1`).
2. Embedding the corresponding OCFL specification document (e.g. `ocfl_spec_1.1.md`).
3. Configuring storage layout extensions (such as Flat Layout `0002` or Hashed N-Tuple Layout `0004`) if specified in `--default-storageroot-extensions` or configured via TOML.

---

## Parameters & Options

### Positional Parameters

| Parameter | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `<storage-root>` | String | **Yes** | Target path or S3 URI for the OCFL storage root (e.g. `/data/ocfl-repo`, `C:\data\ocfl`, `s3://my-bucket/repo`). |

### Command Options

| Option | Alias | Default | TOML Key (`[Init]`) | Description |
| :--- | :--- | :--- | :--- | :--- |
| `-v, --ocfl-version=<version>` | | `1.1` | `OCFLVersion` | OCFL specification version (`1.0`, `1.1`). |
| `-d, --digest=<algorithm>` | | `sha512` | `DigestAlgorithm` | Default digest algorithm (`sha512`, `sha256`, `blake2b-512`). |
| `--default-storageroot-extensions=<folder>` | | *(none)* | `DefaultStorageRootExtensions` | Path to directory containing initial storage root extension configurations. |
| `--no-compress` | | `false` | | Do not compress data when creating archive storage roots (zip). |
| `-c, --config=<file>` | | *(standard)* | *(CLI flag)* | Path to custom `gocfl.toml` configuration file. |
| `-q, --quiet` | | `false` | | Suppress informational console output. |
| `-h, --help` | | | | Display help message and exit. |

### S3 & Cloud Storage Options

| Option | Alias | TOML Key (`[S3]`) | Description |
| :--- | :--- | :--- | :--- |
| `--s3-endpoint=<url>` | | `endpoint` | Custom S3 endpoint URL (e.g. `http://localhost:9000` for MinIO/LocalStack). |
| `--s3-region=<region>` | | `region` | AWS/S3 region identifier (e.g. `eu-central-1`). |
| `--s3-access-key-id=<key>` | `--s3-key` | `accessKeyId` | S3 Access Key ID. |
| `--s3-secret-access-key=<secret>` | `--s3-secret` | `accessKey` | S3 Secret Access Key. |

---

## TOML Configuration

Default settings for `init` can be defined in `gocfl.toml`:

```toml
[Init]
OCFLVersion = "1.1"
DigestAlgorithm = "sha512"
DefaultStorageRootExtensions = "/etc/gocfl/extensions/storageroot"

[S3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accessKeyId = "minioadmin"
accessKey = "minioadmin"
```

CLI options override settings from the TOML configuration file.

---

## Examples

### 1. Initialize a Local Storage Root (Default OCFL 1.1 with SHA-512)

```bash
gocfl init /var/data/ocfl-storage
```

**Created files in `/var/data/ocfl-storage`:**
```text
/var/data/ocfl-storage/
├── 0=ocfl_1.1
└── ocfl_spec_1.1.md
```

### 2. Initialize with OCFL 1.0 and SHA-256

```bash
gocfl init /var/data/legacy-ocfl -v 1.0 -d sha256
```

### 3. Initialize with Custom Storage Root Extensions (e.g. Hashed Layout)

```bash
gocfl init /var/data/hashed-repo \
  --default-storageroot-extensions /etc/gocfl/extensions/0004-hashed-n-tuple
```

### 4. Initialize an S3 Storage Root (AWS or MinIO)

```bash
gocfl init s3://my-ocfl-bucket/repository \
  --s3-endpoint http://localhost:9000 \
  --s3-region us-east-1 \
  --s3-access-key-id minioadmin \
  --s3-secret-access-key minioadmin
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| `0` | Success. Storage root initialized successfully. |
| `1` | Error (e.g. invalid path, missing parameters, target directory cannot be created or is not empty). |

---

## See Also

- [CLI Overview](cli.md)
- [`gocfl add`](add.md) — Ingest objects into an initialized storage root
- [`gocfl create`](create.md) — Initialize a storage root and ingest an object in a single step
- [`gocfl validate`](validate.md) — Validate the storage root structure
- [Configuration Reference](config.md)
