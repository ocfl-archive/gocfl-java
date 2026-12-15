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
                    [--ext-NNNN-metafile-source=<url>]
                    [--ext-NNNN-mets-descriptive-metadata=<ref>]
                    [--ext-NNNN-timestamp-tsa=<url>]
                    [--ext-NNNN-content-subpath-area=<area>]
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
| `-i, --object-id=<id>` | | *(from folder name)* | `[add]` `objectid` | Object ID for the new OCFL object. |
| `-p, --object-path=<path>` | | *(derived by layout)* | `[add]` `objectpath` | Explicit relative storage path for the object. |
| `-v, --ocfl-version=<version>` | | `1.1` | `[init]` `ocflversion` | OCFL specification version (`1.0`, `1.1`). |
| `-d, --digest=<algorithm>` | | `sha512` | `[init]` / `[add]` `digest` | Digest algorithm for inventory checksums (`sha512`, `sha256`, `blake2b-512`). |
| `-m, --message=<msg>` | | `"Initial commit"` | `[add]` `message` | Commit message for version `v1`. |
| `-u, --user-name=<name>` | | *(system user)* | `[add.user]` `name` | Author/committer name. |
| `-a, --user-address=<uri>` | | `mailto:<user>@localhost` | `[add.user]` `address` | Author email address/URI. |
| `--fixity=<algorithms>` | | *(none)* | `[add]` `fixity` | List of additional fixity checksums to compute. |
| `--deduplicate[=true\|false]` | | `false` | `[add]` `deduplicate` | Enable deduplication of identical files. |
| `--default-storageroot-extensions=<folder>` | | *(none)* | `[init]` `storagerootextensions` | Initial storage root extension configurations. |
| `--default-object-extensions=<folder>` | | *(none)* | `[add]` `objectextensions` | Initial object extension configurations. |
| `--no-compress` | | `false` | | Do not compress payload in archive/zip storage roots. |
| `-c, --config=<file>` | | *(standard)* | *(CLI flag)* | Path to custom `gocfl.toml` configuration file. |
| `-q, --quiet` | | `false` | | Suppress informational console output. |
| `-h, --help` | | | | Display help message and exit. |

### Extension Options

| Option | TOML Key (`[extension.<name>]`) | Description |
| :--- | :--- | :--- |
| `--ext-NNNN-metafile-source=<url\|path>` | `[extension.NNNN-metafile] source` | URL or file path containing metadata for `NNNN-metafile`. Supports `$ID` token. **Required** when `NNNN-metafile` is active. |
| `--ext-NNNN-mets-descriptive-metadata=<ref>` | `[extension.NNNN-mets] descriptive-metadata` | Reference to archived descriptive metadata file in METS manifest. |
| `--ext-NNNN-timestamp-tsa=<url>` | `[extension.NNNN-timestamp] tsa` | Time Stamping Authority service URL for RFC 3161 timestamps. |
| `--ext-NNNN-content-subpath-area=<area>` | `[extension.NNNN-content-subpath] area` | Subpath area identifier (default: `"content"`). |

### S3 & Cloud Storage Options

| Option | Alias | TOML Key (`[s3]`) | Description |
| :--- | :--- | :--- | :--- |
| `--s3-endpoint=<url>` | | `endpoint` | Custom S3 endpoint URL (e.g. `http://localhost:9000`). |
| `--s3-region=<region>` | | `region` | AWS/S3 region identifier (e.g. `eu-central-1`). |
| `--s3-access-key-id=<key>` | `--s3-key` | `accesskeyid` | S3 Access Key ID. |
| `--s3-secret-access-key=<secret>` | `--s3-secret` | `accesskey` | S3 Secret Access Key. |

---

## TOML Configuration

Because `gocfl create` combines storage root initialization and object ingestion into a single workflow, it does **not** define a separate `[create]` section in `gocfl.toml`. Instead, it automatically inherits and applies default settings from the **`[init]`** section (for storage root options) and the **`[add]`** section (for object, metadata, and digest options):

```toml
[init]
ocflversion = "1.1"
digest = "sha512"
storagerootextensions = "/etc/gocfl/extensions/storageroot"

[add]
message = "Initial commit"
digest = "sha512"
fixity = ["sha256", "md5"]
deduplicate = false
objectextensions = "/etc/gocfl/extensions/object"

[add.user]
name = "Jürgen Enge"
address = "mailto:juergen@info-age.net"

[extension.NNNN-metafile]
source = "/etc/gocfl/metadata/$ID.json"

[s3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accesskeyid = "minioadmin"
accesskey = "minioadmin"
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

### 2. Create with `NNNN-metafile` Extension Metadata Source

```bash
gocfl create /var/data/new-ocfl-repo /data/incoming/dataset-01 \
  -i "uid:testing123" \
  --ext-NNNN-metafile-source "file:///data/incoming/info.json"
```

### 3. Create in S3 Cloud Storage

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
