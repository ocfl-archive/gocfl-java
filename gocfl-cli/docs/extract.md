# `gocfl extract` — Extract Object Versions

The `extract` command exports the state of a specific version (or the latest version) of an OCFL object from an OCFL storage root into a destination folder.

---

## Synopsis

```bash
gocfl extract [OPTIONS] <storage-root> <target-folder>
```

```text
Usage: gocfl extract [-hqV] [-c=<file>] [-i=<objectId>] [-p=<objectPath>]
                     [--area=<area>] [--version=<version>]
                     [--with-manifest]
                     [--default-object-extensions=<folder>]
                     [--s3-endpoint=<url>] [--s3-region=<region>]
                     [--s3-access-key-id=<key>] [--s3-secret-access-key=<secret>]
                     <storage-root> <target-folder>
```

---

## Description

`gocfl extract` reconstructs the logical directory tree of an OCFL object version and copies the physical files from `content/` directories into `<target-folder>`:
1. Locates the object by `--object-id` or `--object-path`.
2. Resolves the requested version (`--version v1`, `--version v2`, or default `latest`).
3. Reconstructs all files as mapped in `inventory.json`'s `state` block for that version.
4. Ensures the target folder does not overwrite an existing non-empty directory.
5. Optionally creates a manifest file in the extraction folder when `--with-manifest` is specified.

---

## Parameters & Options

### Positional Parameters

| Parameter | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `<storage-root>` | String | **Yes** | Path or S3 URI to the OCFL storage root. |
| `<target-folder>` | String | **Yes** | Path or S3 URI to the empty target destination folder. |

### Command Options

| Option | Alias | Default | TOML Key (`[Extract]`) | Description |
| :--- | :--- | :--- | :--- | :--- |
| `-i, --object-id=<id>` | | *(none)* | `ObjectID` | Object ID of the OCFL object to extract. |
| `-p, --object-path=<path>` | | *(none)* | `ObjectPath` | Relative path of the object inside the storage root. |
| `--version=<version>` | | `"latest"` | `Version` | Version identifier to extract (e.g. `v1`, `v2`, `latest`). |
| `--with-manifest` | | `false` | `WithManifest` | Generate manifest checksum file in target directory. |
| `--area=<area>` | | `"content"` | `Area` | Content area to extract. |
| `--default-object-extensions=<folder>` | | *(none)* | `DefaultObjectExtensions` | Folder with initial object extension configurations. |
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

Default settings for `extract` can be configured under `[Extract]` in `gocfl.toml`:

```toml
[Extract]
ObjectID = "urn:dataset:2026-001"
Version = "latest"
WithManifest = true
Area = "content"

[S3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accessKeyId = "minioadmin"
accessKey = "minioadmin"
```

---

## Examples

### 1. Extract Latest Version of an Object

```bash
gocfl extract /var/data/ocfl-storage /tmp/extracted-dataset \
  -i "urn:dataset:2026-001"
```

### 2. Extract a Specific Historical Version (`v1`)

```bash
gocfl extract /var/data/ocfl-storage /tmp/dataset-v1 \
  -i "urn:dataset:2026-001" \
  --version v1
```

### 3. Extract by Object Path

```bash
gocfl extract /var/data/ocfl-storage /tmp/dataset-export \
  -p "pairtree/ob/j1/obj1"
```

### 4. Extract from S3 to Local Filesystem

```bash
gocfl extract s3://my-ocfl-bucket/repository /data/local-export \
  -i "urn:s3:obj:003" \
  --s3-endpoint http://localhost:9000 \
  --s3-access-key-id minioadmin \
  --s3-secret-access-key minioadmin
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| `0` | Success. Version files extracted successfully. |
| `1` | Error (e.g. object not found, version does not exist, target folder is not empty). |

---

## See Also

- [CLI Overview](cli.md)
- [`gocfl add`](add.md) — Create and ingest new objects
- [`gocfl update`](update.md) — Add new versions to existing objects
- [`gocfl validate`](validate.md) — Validate object integrity
- [Configuration Reference](config.md)
