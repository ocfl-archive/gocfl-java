# `gocfl test` (alias: `fixtures`)

Validates `gocfl-java` against OCFL specification test fixture suites — matching the Go `gocfl test` command.

---

## Syntax

```bash
gocfl test [fixture-path-or-url] [options]
gocfl fixtures [fixture-path-or-url] [options]
```

If no positional argument is supplied, `[test].fixturepath` from `gocfl.toml` is used.

---

## Supported Sources

- **HTTP(S) `.zip` URL:** Downloaded automatically to a temporary directory, safely extracted (with Zip-Slip protection), and cleaned up after the run (e.g. `https://github.com/OCFL/fixtures/archive/refs/heads/main.zip`).
- **Local `.zip` Archive:** Extracted temporarily and validated without modifying the archive.
- **Local Directory:** Supports:
  - Fixture roots containing `1.0/` and/or `1.1/`
  - Single version directories containing `good-objects/`, `warn-objects/`, and `bad-objects/`
  - GitHub archive wrapper folders (e.g. `fixtures-main/`)
  - Flat directories of fixture objects
- **`s3://`, `s3x://`, and `vfs:/` URIs:** Opened read-only via `CliPathResolver` and `VirtualFileSystem`.

> **Windows Note (CRLF):** If you run `gocfl test` against a local directory on Windows that was checked out with Git `core.autocrlf=true`, `TestCommand` prints a warning because CRLF line endings break SHA-512 checksums. For byte-exact reference runs on Windows, pass the GitHub `.zip` URL directly or use a `.zip` archive.

---

## Options

| Option | Alias | Description | TOML Mapping |
| :--- | :--- | :--- | :--- |
| `--object-path <name>` | `-p` | Filter execution to a single fixture folder name. | `[test].objectpath` |
| `--skip-content` | | Skip content fixture create/extract tests. | |
| `--report-md <file>` | | Write a Markdown test report (including source metadata, per-fixture status table, and summary) to the given file. | |
| `--quiet` | `-q` | Suppress informative console output. | |
| `--help` | `-h` | Show command help and exit. | |

---

## Examples

### Run Official OCFL Fixtures from GitHub (Recommended on Windows)

```powershell
.\gocfl-cli\run-cli.ps1 --log-level ERROR test https://github.com/OCFL/fixtures/archive/refs/heads/main.zip --report-md fixture-report.md
```

### Run Against a Local `.zip` Archive

```bash
gocfl test ./fixtures-main.zip --report-md fixture-report.md
```

### Filter a Single Fixture

```bash
gocfl test https://github.com/OCFL/fixtures/archive/refs/heads/main.zip -p minimal_one_version_one_file
```

### Latest Fixture Test Results

See [**`docs/tests/fixture-test-report.md`**](../../docs/tests/fixture-test-report.md) for a complete, current live run against `https://github.com/OCFL/fixtures/archive/refs/heads/main.zip` (156 fixtures: 112 passed, 44 failed, 0 skipped — 100% of `good-objects` and `warn-objects` passing).
