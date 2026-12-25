# `gocfl stat` (alias: `info`)

Displays structured statistics for an OCFL storage root or a single OCFL object. Corresponds to the Go `gocfl stat` (alias `info`) command.

---

## Syntax

```bash
gocfl stat <path> [options]
gocfl info <path> [options]
```

`<path>` accepts local paths, `file://`, `s3://`, `s3x://`, and `vfs:/` / `vfs://` URIs.

---

## Options

| Option | Alias | Description | TOML Mapping |
| :--- | :--- | :--- | :--- |
| `--object-path <path>` | `-p` | Restrict statistics to the object at the given path inside the storage root. | `[stat].objectpath` |
| `--object-id <id>` | `-i` | Restrict statistics to the object with the given identifier (mutually exclusive with `-p`). | `[stat].objectid` |
| `--stat-info <fields>` | | Comma-separated list of fields to output. | `[stat].info` |
| `--quiet` | `-q` | Suppress informative logger output. | |
| `--help` | `-h` | Show command help and exit. | |

### Supported `--stat-info` Values

- `Objects`
- `ObjectVersions`
- `ObjectVersionState`
- `ObjectManifest`
- `ObjectFolders`
- `Extension`
- `ExtensionConfigs`
- `ObjectExtension`
- `ObjectExtensionConfigs`

---

## Examples

```bash
# Full statistics for a local storage root
gocfl stat /path/to/storage-root

# Filtered object info over a configured [vfs] mount using alias 'info'
gocfl --config gocfl.toml info vfs:/archive/repo -i obj-vfs-1 --stat-info Objects,ObjectVersions -q
```
