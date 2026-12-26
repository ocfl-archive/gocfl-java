# GOCFL TOML Configuration Reference (`gocfl.toml`)

`gocfl-cli` utilizes the [TOML](https://toml.io/) (Tom's Obvious, Minimal Language) format for user, system, and command-level configuration. It provides 100% configuration file parity with the original Go `gocfl` tool.

---

## Configuration Precedence & Resolution

When executing any `gocfl` command, effective settings are resolved in the following priority order (highest to lowest):

```mermaid
graph TD
    CLI["1. CLI Flags & Options<br/>(--user-name, --message, -d, etc.)"] --> RES["Effective Configuration"]
    CUSTOM["2. Explicit Custom Config<br/>(--config / -c &lt;file&gt;)"] --> RES
    DISCOVERY["3. Auto-Discovered TOML File<br/>(~/gocfl/gocfl.toml, /etc/gocfl.toml)"] --> RES
    EMBEDDED["4. Embedded default.toml<br/>(Bundled in JAR)"] --> RES
```

1. **Command-Line Arguments & Flags:** Values explicitly supplied on the command line always override any configuration file setting.
2. **Custom TOML Config File:** Passed via `--config <path>` or `-c <path>`.
3. **Standard Search Paths:** Looked up in order if no `--config` flag is supplied:
   - `~/gocfl/gocfl.toml` (or `%USERPROFILE%\gocfl\gocfl.toml` on Windows)
   - `/etc/gocfl.toml`
   - `/opt/gocfl/gocfl.toml`
4. **Embedded `default.toml`:** The baseline configuration packaged inside the `gocfl-cli` JAR.

---

## Global Options

Top-level properties in `gocfl.toml`:

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `[log].level` | String | `"INFO"` | Logging verbosity: `"TRACE"`, `"DEBUG"`, `"INFO"`, `"WARN"`, `"ERROR"`. |
| `defaultarea` | String | `"content"` | Default OCFL content sub-area inside version folders. |
| `lazyextensionconfig` | Boolean | `false` | Disable strict validation for unknown extension configurations. |

```toml
defaultarea = "content"
lazyextensionconfig = false

[log]
level = "INFO"
```

---

## Amazon S3 & Cloud Storage Configuration (`[s3]`)

Defines endpoint overrides and credentials for S3 and S3-compatible object stores (MinIO, Ceph, LocalStack, AWS S3):

```toml
[s3]
endpoint = "http://localhost:9000"       # Custom S3 endpoint URL
region = "eu-central-1"                  # AWS/S3 region identifier
accesskeyid = "AKIAIOSFODNN7EXAMPLE"     # S3 Access Key ID
accesskey = "wJalrXUtnFEMI/K7MDENG..."   # S3 Secret Access Key
```

| Key | Description |
| :--- | :--- |
| `endpoint` | S3 endpoint URL override. |
| `region` | AWS/S3 region. |
| `accesskeyid` | AWS/S3 Access Key ID. |
| `accesskey` | AWS/S3 Secret Access Key. |

---

## Extension Configuration (`[extension]`)

The `[extension]` table allows you to configure runtime parameters for OCFL community and custom extensions. This provides complete parity with Go `gocfl`'s `--ext-*` flags and TOML configuration files.

```toml
[extension]

[extension.NNNN-metafile]
source = "D:/aiptest0/metadata/$ID.json"             # Path, URI, or URL to source metadata

[extension.NNNN-mets]
descriptive-metadata = "ead:metadata:ead.xml"         # Reference to archived descriptive metadata

[extension.NNNN-timestamp]
tsa = "https://freetsa.org/tsr"                       # RFC 3161 Time Stamping Authority URL

[extension.NNNN-content-subpath]
area = "content"                                      # Default content area for subpath layout
```

### Extension Parameter Reference

| Extension Table | Key | CLI Flag Equivalent | Description |
| :--- | :--- | :--- | :--- |
| `[extension.NNNN-metafile]` | `source` | `--ext-NNNN-metafile-source` | Path or URL to metadata file. Supports `$ID` placeholder. **Required** for `create`, `add`, `update` when `NNNN-metafile` is active. |
| `[extension.NNNN-metafile]` | `target` | `--ext-NNNN-metafile-target` | Target directory for extracted metadata during `extract`. |
| `[extension.NNNN-mets]` | `descriptive-metadata` | `--ext-NNNN-mets-descriptive-metadata` | Reference to descriptive metadata file (e.g. `ead:metadata:ead.xml`). |
| `[extension.NNNN-timestamp]` | `tsa` | `--ext-NNNN-timestamp-tsa` | RFC 3161 Time Stamping Authority service URL. |
| `[extension.NNNN-content-subpath]` | `area` | `--ext-NNNN-content-subpath-area` | Subpath area identifier (default: `"content"`). |

### Dynamic `$ID` Placeholder
In metadata source URLs and file paths, the `$ID` token is automatically replaced with the target OCFL object's identifier (e.g., `uid:testing123`):

```toml
[extension.NNNN-metafile]
source = "https://metadata.example.org/api/objects/$ID/info.json"
```

### Supported Source Schemes
* **Local Filesystem Paths:** `D:/aiptest0/metadata/$ID.json`, `/var/data/metadata.json`, `../relative/info.json`
* **File URIs:** `file:///D:/aiptest0/metadata/$ID.json`, `file:///etc/gocfl/info.json`
* **HTTP & HTTPS URLs:** `https://my-server.local/metadata/$ID.json` (fetched with schema validation during ingest)

---

## Command Sections

### 1. `[init]` — Repository Initialization

Configures defaults for [`gocfl init`](init.md):

```toml
[init]
ocflversion = "1.1"                       # "1.0" or "1.1"
digest = "sha512"                         # "sha512", "sha256", "blake2b-512"
storagerootextensions = "/etc/gocfl/extensions/storageroot"
```

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `ocflversion` | String | `"1.1"` | OCFL specification version. |
| `digest` | String | `"sha512"` | Default manifest digest algorithm. |
| `storagerootextensions` | String | `""` | Folder with extension configs for the storage root. |

---

### 2. `[add]` — Object Ingest & Commit

Configures defaults for [`gocfl add`](add.md):

```toml
[add]
message = "Initial commit"
digest = "sha512"
fixity = ["sha256", "sha1", "md5"]
deduplicate = true
nocompress = true
objectextensions = "/etc/gocfl/extensions/object"

[add.user]
name = "Jürgen Enge"
address = "mailto:juergen@info-age.net"
```

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `message` | String | `"initial commit"` | Default commit message. |
| `digest` | String | `"sha512"` | Manifest digest algorithm. |
| `fixity` | List<String> | `["sha256", "sha1", "md5"]` | List of fixity algorithms to compute. |
| `deduplicate` | Boolean | `false` | Deduplicate identical files across the object. |
| `nocompress` | Boolean | `true` | Ingest files without compression. |
| `objectextensions` | String | `""` | Folder with initial object extensions. |
| `user.name` | String | `"unknown user"` | Author name recorded in inventory metadata. |
| `user.address` | String | `https://github.com/ocfl-archive/gocfl` | Author URI/email recorded in inventory metadata. |

> **Note on `gocfl create`:**  
> The `create` command does not require or define a separate `[create]` section. It automatically inherits and applies settings directly from both `[init]` (for storage root parameters) and `[add]` (for object parameters).

---

### 3. `[update]` — Object Version Updates

Configures defaults for [`gocfl update`](update.md):

```toml
[update]
message = "update"
digest = "sha512"
deduplicate = true
nocompress = true
echo = true

[update.user]
name = "Jürgen Enge"
address = "mailto:juergen@info-age.net"
```

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `message` | String | `"update"` | Version commit message. |
| `digest` | String | `"sha512"` | Manifest digest algorithm. |
| `deduplicate` | Boolean | `true` | Deduplicate identical files against existing object content. |
| `nocompress` | Boolean | `true` | Update files without compression. |
| `echo` | Boolean | `true` | If true, version state exactly mirrors the source folder (deleted files are omitted). |
| `user.name` | String | `"unknown user"` | Author name for updated version. |
| `user.address` | String | `https://github.com/ocfl-archive/gocfl` | Author email/URI. |

---

### 4. `[extract]` — Object Extraction

Configures defaults for [`gocfl extract`](extract.md):

```toml
[extract]
version = "latest"                        # "latest", "v1", "v2", ...
manifest = false                          # Generate manifest checksum file
area = "content"                          # Target area
```

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `objectid` | String | `""` | Default object ID to extract. |
| `objectpath` | String | `""` | Default object path to extract. |
| `version` | String | `"latest"` | Target version identifier. |
| `manifest` | Boolean | `false` | Generate manifest checksum file in target directory. |
| `area` | String | `"content"` | Target data area. |

---

### 5. `[validate]` — Verification & Health Checks

Configures defaults for [`gocfl validate`](validate.md):

```toml
[validate]
objectid = ""                             # Leave empty to validate all objects
objectpath = ""
```

---

### 6. `[initconfig]` — Configuration Initializer

Configures defaults for [`gocfl initconfig`](initconfig.md):

```toml
[initconfig]
configfolder = "~/gocfl"
tomlfile = "gocfl.toml"
extensionfolder = "extensions"
scriptfolder = "scripts"
fullconfig = false
extensions = true
scripts = true
storagerootextensions = []
objectextensions = []
```

---

### 7. `[stat]` — Storage Root & Object Statistics

Configures defaults for [`gocfl stat`](stat.md) (alias: `info`):

```toml
[stat]
info = [
    "ExtensionConfigs",
    "Objects",
    "ObjectVersionState",
    "ObjectManifest",
    "ObjectFolders",
    "Extension",
    "ObjectVersions",
    "ObjectExtension",
    "ObjectExtensionConfigs"
]
```

---

### 8. `[extractmeta]` — Metadata Extraction

Configures defaults for [`gocfl extractmeta`](extractmeta.md):

```toml
[extractmeta]
version = "latest"
format = "json"
```

---

### 9. `[test]` — OCFL Fixture Test Suite

Configures defaults for [`gocfl test`](test.md) (alias: `fixtures`):

```toml
[test]
fixturepath = "https://github.com/OCFL/fixtures/archive/refs/heads/main.zip"
```

---

### 10. `[vfs]` — Virtual FileSystem Mounts (`filesystem-config`)

`gocfl-cli` uses `org.objectspace:filesystem-config:0.0.3` (`VfsConfigLoader`) to mount named filesystems directly from `gocfl.toml`. Mounts are addressed via `vfs:/<name>/...` or `vfs://<name>/...` URIs across all subcommands. Local OS roots remain accessible without overriding configured VFS mount names.

```toml
[vfs.archive]
type = "os"
readonly = false

[vfs.archive.os]
basedir = "D:/ocfl/archive"

[vfs.cloud]
type = "s3"
readonly = false

[vfs.cloud.s3]
endpoint = "%GOCFL_S3_ENDPOINT%"
region = "%GOCFL_S3_REGION%"
accesskeyid = "%GOCFL_S3_ACCESS_KEY_ID%"
secretaccesskey = "%GOCFL_S3_ACCESS_KEY%"
bucket = "my-ocfl-bucket"
```

---

### 11. Environment Variable Expansion (`%VAR%`)

Go-style `%VAR%` placeholders are expanded via `VfsConfig.resolveEnv` in `ConfigLoader` for `[s3]` and `[aes]` fields as well as `[vfs]` backend configurations:

```toml
[s3]
endpoint = "%GOCFL_S3_ENDPOINT%"
region = "%GOCFL_S3_REGION%"
accesskeyid = "%GOCFL_S3_ACCESS_KEY_ID%"
accesskey = "%GOCFL_S3_ACCESS_KEY%"
```

---

## Full Annotated Example (`gocfl.toml`)

```toml
# ==============================================================================
# GOCFL Master Configuration File
# ==============================================================================

defaultarea = "content"
lazyextensionconfig = false

[log]
level = "INFO"

# --- Amazon S3 & Cloud Storage ---
[s3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accesskeyid = "minioadmin"
accesskey = "minioadmin"

# --- Storage Root Initialization ---
[init]
ocflversion = "1.1"
digest = "sha512"

# --- Initial Object Ingest ---
[add]
message = "Initial commit"
digest = "sha512"
fixity = ["sha256", "sha1", "md5"]
deduplicate = false

[add.user]
name = "Jürgen Enge"
address = "mailto:juergen@info-age.net"

# --- Version Updates ---
[update]
message = "Update object"
digest = "sha512"
deduplicate = true
echo = true

[update.user]
name = "Jürgen Enge"
address = "mailto:juergen@info-age.net"

# --- Object Extraction ---
[extract]
version = "latest"
manifest = false
area = "content"

# --- Validation ---
[validate]

# --- Config & Template Generator ---
[initconfig]
configfolder = "~/gocfl"
tomlfile = "gocfl.toml"
extensionfolder = "extensions"
scriptfolder = "scripts"
fullconfig = false
extensions = true
scripts = true
storagerootextensions = []
objectextensions = []
```

---

## See Also

- [CLI Overview & Architecture](cli.md)
- [`gocfl init`](init.md)
- [`gocfl add`](add.md)
- [`gocfl create`](create.md)
- [`gocfl update`](update.md)
- [`gocfl extract`](extract.md)
- [`gocfl extractmeta`](extractmeta.md)
- [`gocfl validate`](validate.md)
- [`gocfl stat`](stat.md)
- [`gocfl test`](test.md)
- [`gocfl initconfig`](initconfig.md)
- [`gocfl version`](version.md)
