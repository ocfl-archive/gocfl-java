# `gocfl extractmeta`

Extracts metadata from an OCFL object in JSON or human-readable format, with optional obfuscation. Corresponds to the Go `gocfl extractmeta` command.

---

## Syntax

```bash
gocfl extractmeta <path> [options]
```

`<path>` accepts local paths, `file://`, `s3://`, `s3x://`, and `vfs:/` / `vfs://` URIs.

---

## Options

| Option | Alias | Description | TOML Mapping |
| :--- | :--- | :--- | :--- |
| `--object-path <path>` | `-p` | Object path inside the storage root. | `[extractmeta].objectpath` |
| `--object-id <id>` | `-i` | Object ID to inspect. | `[extractmeta].objectid` |
| `--version <version>` | `-v` | Object version to extract metadata from (default: `latest`). | `[extractmeta].version` |
| `--format <fmt>` | `-f` | Output format: `json` or `human`. | `[extractmeta].format` |
| `--output <file>` | `-o` | Write output to a file instead of stdout. | `[extractmeta].output` |
| `--obfuscate` | | Obfuscate sensitive metadata fields (e.g. object IDs). | |
| `--quiet` | `-q` | Suppress informative console output. | |
| `--help` | `-h` | Show command help and exit. | |

`OffsetDateTime` timestamps are serialized in ISO-8601 format (`DateTimeFormatter.ISO_OFFSET_DATE_TIME`).

---

## Examples

```bash
# Extract metadata as JSON to a file from a VFS mount
gocfl --config gocfl.toml extractmeta vfs:/archive/repo -i obj-vfs-1 --format json --output meta.json -q

# Extract obfuscated metadata
gocfl --config gocfl.toml extractmeta vfs:/archive/repo -i obj-vfs-1 --obfuscate --output meta-obf.json -q
```
