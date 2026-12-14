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
| `LogLevel` / `[log].level` | String | `"INFO"` | Logging verbosity: `"TRACE"`, `"DEBUG"`, `"INFO"`, `"WARN"`, `"ERROR"`. |
| `DefaultArea` | String | `"content"` | Default OCFL content sub-area inside version folders. |
| `LazyExtensionConfig` | Boolean | `false` | Disable strict validation for unknown extension configurations. |

```toml
LogLevel = "INFO"
DefaultArea = "content"
LazyExtensionConfig = false
```

---

## Amazon S3 & Cloud Storage Configuration (`[S3]`)

Defines endpoint overrides and credentials for S3 and S3-compatible object stores (MinIO, Ceph, LocalStack, AWS S3):

```toml
[S3]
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

## Command Sections

### 1. `[Init]` — Repository Initialization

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

### 2. `[Add]` — Object Ingest & Commit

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
> The `create` command does not require or define a separate `[Create]` section. It automatically inherits and applies settings directly from both `[Init]` (for storage root parameters) and `[Add]` (for object parameters).

---

### 3. `[Update]` — Object Version Updates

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

### 4. `[Extract]` — Object Extraction

Configures defaults for [`gocfl extract`](extract.md):

```toml
[Extract]
Version = "latest"                        # "latest", "v1", "v2", ...
WithManifest = true                       # Generate manifest checksum file
Area = "content"                          # Target area
```

| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `ObjectID` | String | `""` | Default object ID to extract. |
| `ObjectPath` | String | `""` | Default object path to extract. |
| `Version` | String | `"latest"` | Target version identifier. |
| `WithManifest` / `Manifest` | Boolean | `false` | Generate manifest checksum file in target directory. |
| `Area` | String | `"content"` | Target data area. |

---

### 5. `[Validate]` — Verification & Health Checks

Configures defaults for [`gocfl validate`](validate.md):

```toml
[Validate]
ObjectID = ""                             # Leave empty to validate all objects
ObjectPath = ""
```

---

### 6. `[InitConfig]` — Configuration Initializer

Configures defaults for [`gocfl initconfig`](initconfig.md):

```toml
[InitConfig]
ConfigFolder = "~/gocfl"
TomlFile = "gocfl.toml"
ExtensionFolder = "extensions"
ScriptFolder = "scripts"
FullConfig = false
Extensions = true
Scripts = true
```

---

## Full Annotated Example (`gocfl.toml`)

```toml
# ==============================================================================
# GOCFL Master Configuration File
# ==============================================================================

LogLevel = "INFO"
DefaultArea = "content"
LazyExtensionConfig = false

# --- Amazon S3 & Cloud Storage ---
[S3]
endpoint = "http://localhost:9000"
region = "eu-central-1"
accessKeyId = "minioadmin"
accessKey = "minioadmin"

# --- Storage Root Initialization ---
[Init]
OCFLVersion = "1.1"
DigestAlgorithm = "sha512"

# --- Initial Object Ingest ---
[Add]
UserName = "Jürgen Enge"
UserAddress = "mailto:juergen@info-age.net"
Message = "Initial commit"
DigestAlgorithm = "sha512"
Fixity = ["sha256", "sha1", "md5"]
Deduplicate = false

# --- Version Updates ---
[Update]
UserName = "Jürgen Enge"
UserAddress = "mailto:juergen@info-age.net"
Message = "Update object"
Deduplicate = true
Echo = true

# --- Object Extraction ---
[Extract]
Version = "latest"
WithManifest = false
Area = "content"

# --- Validation ---
[Validate]

# --- Config & Template Generator ---
[InitConfig]
ConfigFolder = "~/gocfl"
TomlFile = "gocfl.toml"
ExtensionFolder = "extensions"
ScriptFolder = "scripts"
FullConfig = false
Extensions = true
Scripts = true
```

---

## See Also

- [CLI Overview & Architecture](cli.md)
- [`gocfl init`](init.md)
- [`gocfl add`](add.md)
- [`gocfl create`](create.md)
- [`gocfl update`](update.md)
- [`gocfl extract`](extract.md)
- [`gocfl validate`](validate.md)
- [`gocfl initconfig`](initconfig.md)
