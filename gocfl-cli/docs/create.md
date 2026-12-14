# `gocfl create` — Combined Storage Root & Object Ingest

The `create` command initializes a new OCFL storage root and directly ingests an initial OCFL object (version `v1`) in a single step.

---

## Synopsis

```bash
gocfl create [OPTIONS] <storage-root> <source-path>
```

```text
Usage: gocfl create [-hqV] [-a=<userAddress>] [-c=<file>] [-d=<digest>]
                    [-i=<objectId>] [-m=<message>] [-p=<objectPath>]
                    [-u=<userName>] [-v=<ocflVersion>]
                    [--deduplicate[=<deduplicate>]] [--no-compress]
                    [--default-object-extensions=<folder>]
                    [--default-storageroot-extensions=<folder>]
                    [--fixity=<fixity>]...
                    [--s3-endpoint=<url>] [--s3-region=<region>]
                    [--s3-access-key-id=<key>] [--s3-secret-access-key=<secret>]
                    <storage-root> <source-path>
```

---

## Description

`gocfl create` combines the actions of [`gocfl init`](init.md) and [`gocfl add`](add.md) into an atomic operation:
1. It validates that `<storage-root>` does not yet contain an OCFL storage root.
2. It initializes the storage root with the specified OCFL version (`1.0` or `1.1`) and digest algorithm (default: `sha512`).
3. It applies any storage root extensions (e.g. storage layout extensions).
4. It ingests `<source-path>` as the first object (version `v1`), computing manifests and fixity blocks.
5. It applies any object extensions.

This is particularly useful in automated batch scripts, testing, or ad-hoc archival workflows where an archive and its first object are created simultaneously.

---

## Parameters & Options

### Positional Parameters

| Parameter | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `<storage-root>` | String | **Yes** | Target path or S3 URI for the new OCFL storage root. |
| `<source-path>` | String | **Yes** | Path or S3 URI to the source directory or file for version `v1`. |

### Command Options

| Option | Alias | Default | TOML Section & Key | Description |
| :--- | :--- | :--- | :--- | :--- |
| `-i, --object-id=<id>` | | *(from folder name)* | `[Add]` `ObjectID` | Object ID for the new OCFL object. |
| `-p, --object-path=<path>` | | *(derived by layout)* | `[Add]` `ObjectPath` | Explicit relative storage path for the object. |
| `-v, --ocfl-version=<version>` | | `1.1` | `[Init]` `OCFLVersion` | OCFL specification version (`1.0`, `1.1`). |
| `-d, --digest=<algorithm>` | | `sha512` | `[Init]` / `[Add]` `DigestAlgorithm` | Digest algorithm for inventory checksums (`sha512`, `sha256`, `blake2b-512`). |
| `-m, --message=<msg>` | | `"Initial commit"` | `[Add]` `Message` | Commit message for version `v1`. |
| `-u, --user-name=<name>` | | *(system user)* | `[Add]` `UserName` | Author/committer name. |
| `-a, --user-address=<uri>` | | `mailto:<user>@localhost` | `[Add]` `UserAddress` | Author email address/URI. |
| `--fixity=<algorithms>` | | *(none)* | `[Add]` `Fixity` | List of additional fixity checksums to compute. |
| `--deduplicate[=true\|false]` | | `false` | `[Add]` `Deduplicate` | Enable deduplication of identical files. |
| `--default-storageroot-extensions=<folder>` | | *(none)* | `[Init]` `DefaultStorageRootExtensions` | Initial storage root extension configurations. |
| `--default-object-extensions=<folder>` | | *(none)* | `[Add]` `DefaultObjectExtensions` | Initial object extension configurations. |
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

Because `gocfl create` combines storage root initialization and object ingestion into a single workflow, it does **not** define a separate `[Create]` section in `gocfl.toml`. Instead, it automatically inherits and applies default settings from the **`[Init]`** section (for storage root options) and the **`[Add]`** section (for object, metadata, and digest options):

```toml
[Init]
OCFLVersion = "1.1"
DigestAlgorithm = "sha512"
DefaultStorageRootExtensions = "/etc/gocfl/extensions/storageroot"

[Add]
UserName = "Jürgen Enge"
UserAddress = "mailto:juergen@info-age.net"
Message = "Initial commit"
Fixity = ["sha256", "md5"]
Deduplicate = false
DefaultObjectExtensions = "/etc/gocfl/extensions/object"

[S3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accessKeyId = "minioadmin"
accessKey = "minioadmin"
```

---

## Examples

### 1. Create a Repository and Ingest Object `obj-001`

```bash
gocfl create /var/data/new-ocfl-repo /data/incoming/obj-001 \
  -i "urn:nbn:ch:ub-001" \
  -m "Initial ingest" \
  -u "Jürgen Enge" \
  -a "mailto:juergen@info-age.net"
```

### 2. Create in S3 Cloud Storage

```bash
gocfl create s3://my-cloud-bucket/repository /data/documents \
  -i "doc-2026" \
  -v 1.1 \
  -d sha512 \
  --s3-endpoint http://localhost:9000 \
  --s3-access-key-id minioadmin \
  --s3-secret-access-key minioadmin
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| `0` | Success. Storage root and object created successfully. |
| `1` | Error (e.g. storage root already exists or is not empty, invalid parameters, missing files). |

---

## See Also

- [CLI Overview](cli.md)
- [`gocfl init`](init.md) — Initialize an empty storage root without ingesting
- [`gocfl add`](add.md) — Ingest objects into an existing storage root
- [`gocfl update`](update.md) — Commit new versions to an existing object
- [Configuration Reference](config.md)
