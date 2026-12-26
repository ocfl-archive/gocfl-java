# Extension Default Configs & Autoconfig (`gocfl-extensions`)

Every extension registered by `GocflExtensions.registerAll(...)` implements `DefaultConfigProvider` and ships its embedded default configuration template(s) under:

```text
gocfl-extensions/src/main/resources/org/objectspace/gocfl/extensions/defaults/
├── object/<extensionName>/config.json
└── storageroot/<extensionName>/config.json
```

Templates are loaded via `DefaultConfigResources.load(String... relativePaths)`.

## Java-Specific Differences vs. Go (`indexer-java`)

In contrast to the Go `gocfl` / `gocfl-extensions` implementation, `NNNN-indexer` in `gocfl-java` delegates to `org.objectspace:indexer` (`indexer-java`), where **Apache Tika** and **Siegfried/DROID** work natively inside the JVM:

```mermaid
flowchart TB
    IDX["IndexerExtension.autoconfig()"]
    TIKA["Apache Tika (in-process)<br/>org.apache.tika.parser.AutoDetectParser<br/>no HTTP server / no localhost:9998"]
    DROID["DROID / Siegfried (in-process)<br/>BinarySignatureIdentifier + Tika fallback<br/>no ~/siegfried/default.sig"]
    FF["FFmpeg (external CLI)<br/>ProgramChecker.findExecutable('ffprobe')"]
    IM["ImageMagick (external CLI)<br/>ProgramChecker.findExecutable('magick' | 'convert'/'identify')"]

    IDX --> TIKA
    IDX --> DROID
    IDX --> FF
    IDX --> IM
```

| Component | Go (`gocfl`) | Java (`gocfl-java` / `indexer-java`) |
|---|---|---|
| **Apache Tika** | External Tika HTTP server (`addressmeta`, HTTP `PUT`) | Embedded in-process via `AutoDetectParser`. `autoconfig()` checks classpath availability only — no HTTP probe. |
| **Siegfried / DROID** | External `siegfried` / `~/siegfried/default.sig` | `DroidAction` uses DROID XML signature files (`DROID_SignatureFile_*.xml`) with built-in Apache Tika magic-byte fallback. `autoconfig()` enables `siegfried.enabled=true` and emits an `info: [droid]` notice pointing to `signaturefile`. |
| **FFmpeg** | External `ffprobe` via `exec.LookPath` | External `ffprobe` via `ProgramChecker.findExecutable("ffprobe")`. |
| **ImageMagick** | External `magick` / `convert` / `identify` | External `magick` (v7) or `convert`/`identify` (v6) via `ProgramChecker.findExecutable(...)`. |

## Extension Matrix

| Extension | Scope | `DefaultConfigProvider` | `InitializableConfig` | `Autoconfigurable` | Embedded Extras |
|---|---|---|---|---|---|
| `initial` (`gocfl-core`) | `object`, `storageroot` | Yes | — | — | `config.json` |
| `NNNN-gocfl-extension-manager` (`gocfl-core`) | `object`, `storageroot` | Yes | — | — | `config.json` (with full layout exclusion list) |
| `0001-digest-algorithms` | `object`, `storageroot` | Yes | — | — | `config.json` |
| `0002-flat-direct-storage-layout` | `storageroot` | Yes | — | — | `config.json` |
| `0003-hash-and-id-n-tuple-storage-layout` | `storageroot` | Yes | — | — | `config.json` |
| `0004-hashed-n-tuple-storage-layout` | `storageroot` | Yes | — | — | `config.json` |
| `0006-flat-omit-prefix-storage-layout` | `storageroot` | Yes | — | — | `config.json` |
| `0007-n-tuple-omit-prefix-storage-layout` | `storageroot` | Yes | — | — | `config.json` |
| `0009-digest-algorithms` | `object` | Yes | — | — | `config.json` |
| `0010-differential-n-tuple-omit-prefix-storage-layout` | `storageroot` | Yes | — | — | `config.json` |
| `0011-direct-clean-path-layout` | `object`, `storageroot` | Yes | — | — | `config.json` |
| `0012-hash-and-no-prefix-id-n-tuple-storage-layout` | `storageroot` | Yes | — | — | `config.json` |
| `NNNN-content-subpath` | `object` | Yes | — | — | `config.json` |
| `NNNN-filesystem` | `object` | Yes | — | — | `config.json` |
| `NNNN-indexer` | `object` | Yes | — | Yes | `config.json` |
| `NNNN-metafile` | `object` | Yes | — | — | `config.json`, `gocfl-info-1.0.json` |
| `NNNN-mets` | `object` | Yes | — | — | `config.json` |
| `NNNN-thumbnail` | `object` | Yes | Yes | Yes | `config.json`, `scripts/{pdf,video}2thumb.{ps1,sh}` |
| `NNNN-timestamp` | `object` | Yes | — | — | `config.json` |

## `NNNN-thumbnail` Scripts

Helper scripts live with the thumbnail extension under:

```text
gocfl-extensions/src/main/resources/org/objectspace/gocfl/extensions/thumbnail/scripts/
├── pdf2thumb.ps1
├── pdf2thumb.sh
├── video2thumb.ps1
└── video2thumb.sh
```

During `ThumbnailExtension.initConfig(scriptFolder, logger)`:

1. Probes `magick`/`convert` (ImageMagick), `gs`/`gswin64c`/`gswin32c` (Ghostscript), and `ffmpeg`.
2. Writes all four scripts into `scriptFolder`, replacing `%%GHOSTSCRIPT%%`, `%%FFMPEG%%`, `%%CONVERT%%` (and corresponding `%%..._PARAMS%%`) placeholders when binaries are discovered.
3. Marks `.sh` scripts executable on POSIX filesystems.
4. Returns an `AutoconfigResult` containing `enable`, `background`, `scriptfolder`, and structured `ConfigNotice` entries.

## Related Documentation

- [Extensions Overview](extensions.md)
- [InitConfig & Autoconfig SPI (`gocfl-core`)](../../gocfl-core/docs/initconfig_autoconfig.md)
- [CLI `initconfig` Command](../../gocfl-cli/docs/initconfig.md)
