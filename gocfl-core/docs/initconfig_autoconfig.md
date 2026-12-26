# Extension Default Configs, InitConfig & Autoconfig (`gocfl-core`)

`gocfl-core` defines the optional extension SPI contracts for embedded default configuration templates, one-shot initialization, runtime environment probing, and structured diagnostic notices. These contracts mirror the design in `ocfl-archive/gocfl` while remaining idiomatic to Java 21.

## Architecture Overview

```mermaid
flowchart LR
    Factory["ExtensionFactory.getRegisteredExtensions(logger)"]
    DCP["DefaultConfigProvider<br/>getDefaultConfigs()"]
    IC["InitializableConfig<br/>initConfig(scriptFolder, logger)"]
    AC["Autoconfigurable<br/>autoconfig(logger)"]
    Res["AutoconfigResult<br/>values + List&lt;ConfigNotice&gt;"]
    CLI["gocfl-cli<br/>initconfig / startup autoconfig"]

    Factory --> DCP
    Factory --> IC
    Factory --> AC
    IC --> Res
    AC --> Res
    DCP --> CLI
    Res --> CLI
```

## Core Contracts (`org.objectspace.gocfl.ocfl.extension`)

| Type | Kind | Responsibility |
|---|---|---|
| `DefaultConfigProvider` | Interface | Exposes embedded default OCFL extension configs keyed by relative path (`object/...`, `storageroot/...`). |
| `InitializableConfig` | Interface | Performs one-time setup during `initconfig` (e.g. extracting helper scripts) and returns an `AutoconfigResult`. |
| `Autoconfigurable` | Interface | Probes the runtime environment without writing files and returns an `AutoconfigResult`. |
| `AutoconfigResult` | Class | Combines `Map<String, String> values` with `List<ConfigNotice> notices` and helpers (`putValue`, `addInfo`, `addWarning`, `addError`, `hasWarnings`). |
| `ConfigNotice` | Record | Structured diagnostic entry: `(NoticeLevel level, String component, String message, String hint)`. |
| `NoticeLevel` | Enum | `INFO` (`"info"`), `WARNING` (`"warning"`), `ERROR` (`"error"`). |
| `RegisteredExtension` | Record | Tuple `(String name, Extension extension)` yielded by `ExtensionFactory.getRegisteredExtensions(OcflLogger)`. |

## `DefaultConfigProvider`

```java
public interface DefaultConfigProvider {
    Map<String, byte[]> getDefaultConfigs() throws IOException;
}
```

Returned map keys use forward slashes (`/`) and must be rooted under `storageroot/` and/or `object/`:

- `storageroot/initial/config.json`
- `object/initial/config.json`
- `object/NNNN-metafile/config.json`
- `object/NNNN-metafile/gocfl-info-1.0.json`

Built-in extensions in `gocfl-core` implementing `DefaultConfigProvider`:

- `InitialExtensionImpl` (`initial`)
- `GocflExtensionManager` (`NNNN-gocfl-extension-manager`) — includes all storage root layout exclusions (`0002`, `0003`, `0004`, `0006`, `0007`, `0010`, `0011`, `0012`, `NNNN-direct-clean-path-layout`, `NNNN-direct-path-layout`, `NNNN-pairtree-storage-layout`, `NNNN-uri-direct-storage-layout`).

## `AutoconfigResult` and `ConfigNotice`

```java
AutoconfigResult result = new AutoconfigResult()
    .putValue("enabled", "true")
    .addInfo("tika", "Apache Tika enabled (in-process AutoDetectParser)", "")
    .addWarning("ffmpeg", "ffprobe not found; ffmpeg metadata extraction disabled",
                "install ffmpeg/ffprobe and add it to PATH");
```

`ConfigNotice.toString()` formats deterministically:

```text
info: [tika] Apache Tika enabled (in-process AutoDetectParser)
warning: [ffmpeg] ffprobe not found; ffmpeg metadata extraction disabled (install ffmpeg/ffprobe and add it to PATH)
```

## Registry Iteration (`ExtensionFactory`)

`DefaultExtensionFactory.getRegisteredExtensions(OcflLogger)` instantiates every extension registered with a `Supplier<Extension>` in sorted name order, binds the logger, and skips raw `ExtensionCreator`-only registrations. Consumers (`gocfl-cli initconfig` and startup autoconfig) should deduplicate by `extension.getName()` when legacy aliases point to the same extension class.

```mermaid
sequenceDiagram
    participant CLI as InitConfigCommand
    participant F as ExtensionFactory
    participant E as Extension
    CLI->>F: getRegisteredExtensions(logger)
    F-->>CLI: sorted List<RegisteredExtension>
    loop deduplicated by extension.getName()
        opt instanceof DefaultConfigProvider
            CLI->>E: getDefaultConfigs()
            E-->>CLI: Map<relativePath, byte[]>
        end
        alt scripts enabled && instanceof InitializableConfig
            CLI->>E: initConfig(scriptFolder, logger)
            E-->>CLI: AutoconfigResult
        else instanceof Autoconfigurable
            CLI->>E: autoconfig(logger)
            E-->>CLI: AutoconfigResult
        end
    end
```

## Related Documentation

- [OCFL Extensions SPI](extension.md)
- [Extension Factory](factory.md)
- [Built-in Extension Defaults & Autoconfig (`gocfl-extensions`)](../../gocfl-extensions/docs/defaults_and_autoconfig.md)
- [CLI `initconfig` Command](../../gocfl-cli/docs/initconfig.md)
