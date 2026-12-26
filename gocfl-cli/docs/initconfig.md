# `gocfl initconfig` — Configuration & Template Generator

The `initconfig` command initializes the user's GOCFL configuration directory (by default `~/gocfl`), creates a customized `gocfl.toml` file, and extracts default extension templates and scripts.

---

## Synopsis

```bash
gocfl initconfig [OPTIONS] [<config-folder>]
```

```text
Usage: gocfl initconfig [-fhq] [--extension-folder=<extensionFolder>]
                        [--extensions[=<extensions>]] [--fullconfig]
                        [--object-extensions=<ext>[,<ext>...]]
                        [--script-folder=<scriptFolder>]
                        [--scripts[=<scripts>]]
                        [--storageroot-extensions=<ext>[,<ext>...]]
                        [-t=<tomlFile>] [<config-folder>]
```

---

## Description

`gocfl initconfig` sets up a complete working environment for `gocfl` by querying all registered extensions dynamically via `ExtensionFactory.getRegisteredExtensions(logger)`:

1. Resolves the target configuration folder from `[<config-folder>]`, `[initconfig].configfolder` in `gocfl.toml`, or an interactive prompt (`promptConfigFolder`) when neither is set.
2. Extracts embedded OCFL extension default configs from every registered `DefaultConfigProvider` into `<config-folder>/<extension-folder>/` (deduplicated by canonical extension name, optionally filtered by `--storageroot-extensions` / `--object-extensions`).
3. Runs `InitializableConfig.initConfig(scriptFolder, logger)` when `--scripts=true` (e.g. `NNNN-thumbnail` extracts and populates `pdf2thumb.*` and `video2thumb.*`).
4. Runs `Autoconfigurable.autoconfig(logger)` for remaining extensions (e.g. `NNNN-indexer` probes in-process Apache Tika, DROID/Tika fallback, `ffprobe`, and ImageMagick).
5. Generates `gocfl.toml` with resolved extension directory paths and commented autoconfig suggestions grouped by section (`indexer.*`, `thumbnail.*`; thumbnail `mime`/`pronoms` values are formatted as TOML lists). When `--fullconfig` is set (via CLI or `[initconfig].fullconfig`), the full configuration object is serialized via Jackson `TomlMapper`.
6. Prints structured `ConfigNotice` diagnostics (`info`, `warning`, `error`) summarizing detected tools and missing optional dependencies.
7. Protects existing files from accidental overwrite unless `--force` (`-f`) is specified.

```mermaid
flowchart TD
    CMD["gocfl initconfig [&lt;config-folder&gt;]"]
    REG["ExtensionFactory.getRegisteredExtensions(logger)"]
    DCP["DefaultConfigProvider<br/>extract to extensions/{storageroot,object}/"]
    INIT["InitializableConfig<br/>extract scripts + probe tools"]
    AUTO["Autoconfigurable<br/>probe runtime environment"]
    TOML["Write gocfl.toml<br/>+ commented autoconfig keys"]
    OUT["Print structured ConfigNotice report"]

    CMD --> REG
    REG --> DCP
    REG --> INIT
    REG --> AUTO
    DCP --> TOML
    INIT --> TOML
    AUTO --> TOML
    INIT --> OUT
    AUTO --> OUT
    TOML --> OUT
```

### Java-Specific Notes (`NNNN-indexer`)

Unlike the Go CLI, `gocfl-java` runs **Apache Tika in-process** (`AutoDetectParser`, no external Tika HTTP server) and uses **DROID XML signature files** (`DROID_SignatureFile_*.xml`) with a built-in **Apache Tika fallback** instead of `siegfried` / `~/siegfried/default.sig`. External CLI probing applies to `ffprobe`, `magick`/`convert`/`identify`, `gs`/`gswin64c`, and `ffmpeg`.

### Structured Notices

Notices emitted by `initConfig` and `autoconfig` follow the format:

```text
  NNNN-indexer: info: [droid] DROID/Siegfried enabled with built-in Apache Tika fallback (configure signaturefile to a DROID_SignatureFile_*.xml for PRONOM binary signature matching)
  NNNN-indexer: info: [tika] Apache Tika enabled (in-process AutoDetectParser)
  NNNN-indexer: warning: [ffmpeg] ffprobe not found; ffmpeg metadata extraction disabled (install ffmpeg/ffprobe and add it to PATH)
  NNNN-thumbnail: info: [scripts] 4 thumbnail scripts extracted (<config-folder>/scripts)
```

---

## Parameters & Options

### Positional Parameters

| Parameter | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `[<config-folder>]` | Path | No | Target configuration directory. If omitted and `[initconfig].configfolder` is empty, `initconfig` prompts interactively on stdin (default suggestion: `~/gocfl` or `%USERPROFILE%\gocfl` on Windows). |

### Command Options

| Option | Alias | Default | Description |
| :--- | :--- | :--- | :--- |
| `-t, --toml=<file>` | | `"gocfl.toml"` | Name of the generated TOML configuration file. |
| `--fullconfig` | | `false` | Serialize the full configuration object via Jackson `TomlMapper` (with all sections and keys) instead of a minimal starter file. Also configurable via `[initconfig].fullconfig`. |
| `--extensions[=true\|false]` | | `true` | Extract OCFL extension templates into `--extension-folder`. |
| `--extension-folder=<folder>` | | `"extensions"` | Name of subfolder for extension templates. |
| `--storageroot-extensions=<ext>` | | *(all)* | Comma-separated list of storage root default extensions to extract (use `*` for all). Unknown extension names emit a warning. Also configurable via `[initconfig].storagerootextensions`. |
| `--object-extensions=<ext>` | | *(all)* | Comma-separated list of object default extensions to extract (use `*` for all). Unknown extension names emit a warning. Also configurable via `[initconfig].objectextensions`. |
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
├── gocfl.toml
├── extensions/
│   ├── storageroot/
│   │   ├── initial/config.json
│   │   ├── NNNN-gocfl-extension-manager/config.json
│   │   ├── 0001-digest-algorithms/config.json
│   │   ├── 0002-flat-direct-storage-layout/config.json
│   │   ├── 0003-hash-and-id-n-tuple-storage-layout/config.json
│   │   ├── 0004-hashed-n-tuple-storage-layout/config.json
│   │   ├── 0006-flat-omit-prefix-storage-layout/config.json
│   │   ├── 0007-n-tuple-omit-prefix-storage-layout/config.json
│   │   ├── 0010-differential-n-tuple-omit-prefix-storage-layout/config.json
│   │   ├── 0011-direct-clean-path-layout/config.json
│   │   └── 0012-hash-and-no-prefix-id-n-tuple-storage-layout/config.json
│   └── object/
│       ├── initial/config.json
│       ├── NNNN-gocfl-extension-manager/config.json
│       ├── 0001-digest-algorithms/config.json
│       ├── 0009-digest-algorithms/config.json
│       ├── 0011-direct-clean-path-layout/config.json
│       ├── NNNN-content-subpath/config.json
│       ├── NNNN-filesystem/config.json
│       ├── NNNN-indexer/config.json
│       ├── NNNN-metafile/
│       │   ├── config.json
│       │   └── gocfl-info-1.0.json
│       ├── NNNN-mets/config.json
│       ├── NNNN-thumbnail/config.json
│       └── NNNN-timestamp/config.json
└── scripts/
    ├── pdf2thumb.ps1
    ├── pdf2thumb.sh
    ├── video2thumb.ps1
    └── video2thumb.sh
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

### 3. Extract Only Selected Default Extensions

```bash
gocfl initconfig ~/gocfl --storageroot-extensions 0004-hashed-n-tuple-storage-layout --object-extensions NNNN-indexer,NNNN-metafile
```

### 4. Initialize in a Custom Directory with Force Overwrite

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
- [InitConfig & Autoconfig SPI (`gocfl-core`)](../../gocfl-core/docs/initconfig_autoconfig.md)
- [Extension Defaults & Autoconfig (`gocfl-extensions`)](../../gocfl-extensions/docs/defaults_and_autoconfig.md)
