# `gocfl add` — Object Ingest & Version Creation

The `add` command ingests a local or remote directory/file as a new OCFL object (version `v1`) or appends a version to an existing OCFL storage root.

---

## Synopsis

```bash
gocfl add [OPTIONS] <storage-root> <source-path>
```

```text
Usage: gocfl add [-hqV] [-a=<userAddress>] [-c=<file>] [-d=<digest>]
                 [-i=<objectId>] [-m=<message>] [-p=<objectPath>]
                 [-u=<userName>] [--deduplicate[=<deduplicate>]]
                 [--no-compress]
                 [--default-object-extensions=<folder>]
                 [--fixity=<fixity>]...
                 [--s3-endpoint=<url>] [--s3-region=<region>]
                 [--s3-access-key-id=<key>] [--s3-secret-access-key=<secret>]
                 <storage-root> <source-path>
```

---

## Description

`gocfl add` creates a new OCFL object structure inside an existing OCFL Storage Root. It:
1. Calculates cryptographic digests for all files in `<source-path>` (using the object's digest algorithm).
2. Generates optional fixity checksums (MD5, SHA-1, SHA-256, etc.).
3. Performs deduplication if enabled (pointing identical files to the same digest in the manifest).
4. Creates version `v1` (with inventory, inventory digest, and version content directory `v1/content`).
5. Applies object-level extensions configured via `--default-object-extensions` or TOML.

---

## Parameters & Options

### Positional Parameters

| Parameter | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `<storage-root>` | String | **Yes** | Path or S3 URI to the existing OCFL storage root. |
| `<source-path>` | String | **Yes** | Path or S3 URI to the folder (or single file) containing content to ingest. |

### Command Options

| Option | Alias | Default | TOML Key (`[Add]`) | Description |
| :--- | :--- | :--- | :--- | :--- |
| `-i, --object-id=<id>` | | *(from folder name)* | `ObjectID` | Unique persistent identifier for the OCFL object. |
| `-p, --object-path=<path>` | | *(derived by layout)* | `ObjectPath` | Explicit relative storage path inside the storage root. |
| `-m, --message=<msg>` | | `"Initial commit"` | `Message` | Commit message recorded in the inventory for version `v1`. |
| `-u, --user-name=<name>` | | *(system user)* | `UserName` | Author/committer name recorded in inventory metadata. |
| `-a, --user-address=<uri>` | | `mailto:<user>@localhost` | `UserAddress` | Author email address/URI (e.g. `mailto:archivist@unibas.ch`). |
| `-d, --digest=<algorithm>` | | *(from storage root)* | `DigestAlgorithm` | Manifest digest algorithm (`sha512`, `sha256`, `blake2b-512`). |
| `--fixity=<algorithms>` | | *(none)* | `Fixity` | List of additional fixity algorithms to compute (e.g. `--fixity sha256 --fixity md5`). |
| `--deduplicate[=true\|false]` | | `false` | `Deduplicate` | Enable duplicate file detection across the object payload. |
| `--default-object-extensions=<folder>` | | *(none)* | `DefaultObjectExtensions` | Folder with initial extension configurations for new objects. |
| `--no-compress` | | `false` | | Do not compress payload in archive/zip storage roots. |
| `-c, --config=<file>` | | *(standard)* | *(CLI flag)* | Path to custom `gocfl.toml` configuration file. |
| `-q, --quiet` | | `false` | | Suppress informational console output. |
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

Default settings for `add` can be configured under `[Add]` in `gocfl.toml`:

```toml
[Add]
UserName = "Jürgen Enge"
UserAddress = "mailto:juergen@info-age.net"
Message = "Initial ingest of research data"
DigestAlgorithm = "sha512"
Fixity = ["sha256", "sha1", "md5"]
Deduplicate = true

[S3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accessKeyId = "minioadmin"
accessKey = "minioadmin"
```

---

## Examples

### 1. Ingest Directory with Explicit Object ID & Metadata

```bash
gocfl add /var/data/ocfl-storage /data/incoming/dataset-2026 \
  -i "urn:dataset:2026-001" \
  -m "Initial commit of research dataset" \
  -u "Dr. Alice Smith" \
  -a "mailto:alice.smith@unibas.ch"
```

### 2. Ingest with Fixity Checksums and Deduplication

```bash
gocfl add /var/data/ocfl-storage /data/large-archive \
  -i "archive-002" \
  --fixity sha256 \
  --fixity md5 \
  --deduplicate
```

### 3. Ingest Directly into an S3 Storage Root

```bash
gocfl add s3://my-ocfl-bucket/repository /data/dataset-003 \
  -i "urn:s3:obj:003" \
  -m "Direct streaming ingest to S3" \
  --s3-endpoint http://localhost:9000 \
  --s3-access-key-id minioadmin \
  --s3-secret-access-key minioadmin
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| `0` | Success. Object created and ingested successfully. |
| `1` | Error (e.g. storage root not found, source path does not exist, invalid metadata, permission denied). |

---

## See Also

- [CLI Overview](cli.md)
- [`gocfl init`](init.md) — Initialize an OCFL storage root
- [`gocfl create`](create.md) — Combined storage root initialization and object ingest
- [`gocfl update`](update.md) — Add new versions to existing objects
- [`gocfl extract`](extract.md) — Extract object files and versions
- [Configuration Reference](config.md)
