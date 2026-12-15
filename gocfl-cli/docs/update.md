# `gocfl update` — Add Object Versions

The `update` command appends a new version (e.g. `v2`, `v3`, ...) to an existing OCFL object inside an OCFL storage root.

---

## Synopsis

```bash
gocfl update [OPTIONS] <storage-root> <source-path>
```

```text
Usage: gocfl update [-hqV] [-a=<userAddress>] [-c=<file>] [-i=<objectId>]
                    [-m=<message>] [-p=<objectPath>] [-u=<userName>]
                    [--deduplicate[=<deduplicate>]] [--echo[=<echo>]]
                    [--no-compress]
                    [--default-object-extensions=<folder>]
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

`gocfl update` scans an existing OCFL object, loads its current inventory, and creates the next sequential version (`vN`):
1. Identifies the object by `--object-id` or `--object-path`.
2. Computes digests for all incoming files in `<source-path>`.
3. Reuses existing manifest entries for unchanged files (forward delta versioning), only storing new or modified files in `vN/content/`.
4. Records file deletions if `--echo` is enabled (default: `true`), mirroring the state of `<source-path>`.
5. Records the commit author, email, timestamp, and message in the updated `inventory.json`.
6. Generates the new `inventory.json.<digest>` checksum file in the object root and in `vN/`.

---

## Parameters & Options

### Positional Parameters

| Parameter | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `<storage-root>` | String | **Yes** | Path or S3 URI to the OCFL storage root. |
| `<source-path>` | String | **Yes** | Path or S3 URI to the source folder containing updated content. |

### Command Options

| Option | Alias | Default | TOML Key (`[update]`) | Description |
| :--- | :--- | :--- | :--- | :--- |
| `-i, --object-id=<id>` | | *(none)* | `objectid` | Object ID of the OCFL object to update. |
| `-p, --object-path=<path>` | | *(none)* | `objectpath` | Relative path of the object in the storage root. |
| `-m, --message=<msg>` | | `"Update object"` | `message` | Commit message describing the changes in this version. |
| `-u, --user-name=<name>` | | *(system user)* | `user.name` | Author/committer name. |
| `-a, --user-address=<uri>` | | `mailto:<user>@localhost` | `user.address` | Author email address/URI. |
| `--echo[=true\|false]` | | `true` | `echo` | If `true`, the version state exactly mirrors `<source-path>` (deleted source files are omitted from state). |
| `--deduplicate[=true\|false]` | | `false` | `deduplicate` | Deduplicate identical files against existing object content. |
| `--fixity=<algorithms>` | | *(none)* | `fixity` | Additional fixity algorithms to compute for new files. |
| `--default-object-extensions=<folder>` | | *(none)* | `objectextensions` | Folder with initial extension configurations. |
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

Default settings for `update` can be configured under `[update]` in `gocfl.toml`:

```toml
[update]
message = "Automatic periodic update"
deduplicate = true
echo = true

[update.user]
name = "Jürgen Enge"
address = "mailto:juergen@info-age.net"

[extension.NNNN-metafile]
source = "D:/aiptest0/metadata/$ID.json"

[s3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accesskeyid = "minioadmin"
accesskey = "minioadmin"
```

---

## Examples

### 1. Update an Object by ID

```bash
gocfl update /var/data/ocfl-storage /data/workspace/dataset-v2 \
  -i "urn:dataset:2026-001" \
  -m "Added supplementary tables and revised documentation" \
  -u "Dr. Alice Smith" \
  -a "mailto:alice.smith@unibas.ch"
```

### 2. Update with Extension Metadata Source (`NNNN-metafile`)

```bash
gocfl update /var/data/ocfl-storage /data/workspace/dataset-v2 \
  -i "urn:dataset:2026-001" \
  --ext-NNNN-metafile-source "file:///data/metadata/update-v2.json"
```

### 3. Update without Echo (Additive-Only Ingest)

```bash
gocfl update /var/data/ocfl-storage /data/incremental-files \
  -i "urn:dataset:2026-001" \
  --echo=false \
  -m "Added new logs without removing existing files"
```

### 4. Update an S3 Object

```bash
gocfl update s3://my-ocfl-bucket/repository /data/dataset-v3 \
  -i "urn:s3:obj:003" \
  -m "Version 3 update in S3" \
  --s3-endpoint http://localhost:9000 \
  --s3-access-key-id minioadmin \
  --s3-secret-access-key minioadmin
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| `0` | Success. New version committed successfully. |
| `1` | Error (e.g. storage root or object not found, invalid parameters, permission denied). |

---

## See Also

- [CLI Overview](cli.md)
- [`gocfl add`](add.md) — Create the initial object version (`v1`)
- [`gocfl extract`](extract.md) — Extract versions from an object
- [`gocfl validate`](validate.md) — Validate object inventories and checksums
- [Configuration Reference](config.md)
