# `gocfl version` — Build & Dependency Information

The `version` subcommand prints build version details, JVM runtime version, VCS metadata (when available), and all direct Maven `compile`/`runtime` dependencies in a `go.mod`-inspired layout matching `gocfl version` in the Go CLI.

---

## Synopsis

```bash
gocfl version [OPTIONS]
```

```text
Usage: gocfl version [-h]
```

---

## Description

`gocfl version` (`VersionCommand` / `BuildInfo`) runs without loading `gocfl.toml`, initializing VFS mounts, or configuring loggers. It collects metadata from:

1. **Module coordinates & version:** `org.objectspace.gocfl:gocfl-cli`, resolved from `/git.properties` (`git.build.version`), JAR manifest implementation version, or fallback `1.0.0-SNAPSHOT`.
2. **Java runtime:** `java.version` system property.
3. **VCS metadata (optional):** `git.commit.id`, `git.commit.time`, and `git.dirty` from `/git.properties` (emitted when present).
4. **Direct dependencies:** Parsed from the embedded `/META-INF/maven/org.objectspace.gocfl/gocfl-cli/pom.xml` (or local `pom.xml` / `gocfl-cli/pom.xml`), excluding `test`, `provided`, and `import` scopes. Versions are resolved via properties, `META-INF/maven/<groupId>/<artifactId>/pom.properties`, or parent `dependencyManagement`.

For the short single-block version output (including OCFL specification versions and OS info), use the global `--version` / `-V` flag (`VersionProvider`).

---

## Options

| Option | Alias | Description |
| :--- | :--- | :--- |
| `--help` | `-h` | Show this help message and exit. |

---

## Example Output

```bash
gocfl version
```

```text
module org.objectspace.gocfl:gocfl-cli 1.0.0-SNAPSHOT
java 25.0.5
vcs.revision <commit-sha>
vcs.time 2026-12-25T13:09:15Z
vcs.modified false

require (
	org.objectspace.gocfl:gocfl-core 1.0.0-SNAPSHOT
	org.objectspace.gocfl:gocfl-extensions 1.0.0-SNAPSHOT
	info.picocli:picocli 4.7.x
	...
)
```

---

## Exit Codes

| Exit Code | Meaning |
| :--- | :--- |
| `0` | Success. Version and dependency details printed. |

---

## See Also

- [CLI Overview & Architecture](cli.md)
- [`gocfl-cli` README](../README.md)
