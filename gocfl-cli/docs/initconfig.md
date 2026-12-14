# `gocfl initconfig` — Configuration & Template Generator

The `initconfig` command initializes the user's GOCFL configuration directory (by default `~/gocfl`), creates a customized `gocfl.toml` file, and extracts default extension templates and scripts.

---

## Synopsis

```bash
gocfl initconfig [OPTIONS] [<config-folder>]
```

```text
Usage: gocfl initconfig [-fhqV] [--extension-folder=<extensionFolder>]
                        [--extensions[=<extensions>]] [--fullconfig]
                        [--script-folder=<scriptFolder>]
                        [--scripts[=<scripts>]] [-t=<tomlFile>]
                        [<config-folder>]
```

---

## Description

`gocfl initconfig` sets up a complete working environment for `gocfl`:
1. Creates the target configuration folder (default: `~/gocfl`).
2. Generates a starter `gocfl.toml` configuration file (minimal by default, or with all available keys when `--fullconfig` is passed).
3. Extracts embedded OCFL extension configuration templates (e.g. storage layout definitions for `0002-flat-direct-storage-layout`, `0004-hashed-n-tuple-storage-layout`, etc.) into `<config-folder>/extensions/`.
4. Extracts extension scripts into `<config-folder>/scripts/`.
5. Protects existing configuration files from being accidentally overwritten unless `--force` (`-f`) is specified.

---

## Parameters & Options

### Positional Parameters

| Parameter | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `[<config-folder>]` | Path | No | Target configuration directory (default: `~/gocfl` or `%USERPROFILE%\gocfl` on Windows). |

### Command Options

| Option | Alias | Default | Description |
| :--- | :--- | :--- | :--- |
| `-t, --toml=<file>` | | `"gocfl.toml"` | Name of the generated TOML configuration file. |
| `--fullconfig` | | `false` | Generate a comprehensive configuration file with all available keys and comments instead of a minimal setup. |
| `--extensions[=true\|false]` | | `true` | Extract OCFL extension templates into `--extension-folder`. |
| `--extension-folder=<folder>` | | `"extensions"` | Name of subfolder for extension templates. |
| `--scripts[=true\|false]` | | `true` | Extract extension helper scripts into `--script-folder`. |
| `--script-folder=<folder>` | | `"scripts"` | Name of subfolder for extension scripts. |
| `-f, --force` | | `false` | Overwrite existing configuration and template files if they already exist. |
| `-q, --quiet` | | `false` | Suppress informational console output. |
| `-h, --help` | | | Display help message and exit. |

---

## Generated Directory Structure

When running `gocfl initconfig ~/gocfl`, the resulting directory contains:

```text
~/gocfl/
├── gocfl.toml                  # Main configuration file
├── extensions/                 # Ready-to-use extension template configs
│   ├── NNNN-pairtree.json
│   ├── 0002-flat-direct-storage-layout.json
│   ├── 0003-hash-and-id-n-tuple-storage-layout.json
│   ├── 0004-hashed-n-tuple-storage-layout.json
│   ├── 0006-flat-omit-prefix-storage-layout.json
│   ├── 0007-n-tuple-omit-prefix-storage-layout.json
│   ├── 0010-differential-n-tuple-omit-prefix-storage-layout.json
│   ├── 0011-direct-clean-path-layout.json
│   └── 0012-hash-and-no-prefix-id-n-tuple-storage-layout.json
└── scripts/                    # Scripts and utilities
```

---

## Examples

### 1. Default Initialization (in `~/gocfl`)

```bash
gocfl initconfig
```

### 2. Generate Full Configuration with All Options

```bash
gocfl initconfig --fullconfig
```

### 3. Initialize in a Custom Directory with Force Overwrite

```bash
gocfl initconfig /etc/gocfl --force --fullconfig
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| `0` | Success. Configuration files and templates generated successfully. |
| `1` | Error (e.g. folder exists and contains files without `--force`, permission denied). |

---

## See Also

- [CLI Overview](cli.md)
- [Configuration Reference (`gocfl.toml`)](config.md)
- [`gocfl init`](init.md) — Initialize a storage root using generated extension templates
