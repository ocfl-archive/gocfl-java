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

- **HTTP(S) `.zip` URL:** Downloaded automatically to a temporary `.zip` file, read directly via NIO zipfs (`ZipReadOnlyFileSystem`) without extracting to disk, and cleaned up after the run (pinned reference tag: `https://github.com/OCFL/fixtures/archive/refs/tags/1.1.1.zip`).
- **Local `.zip` Archive:** Read directly via `ZipReadOnlyFileSystem` without extracting or modifying the archive.
- **Local Directory:** Supports:
  - Fixture roots containing `1.0/` and/or `1.1/`
  - Single version directories containing `good-objects/` (or `objects/`), `warn-objects/` (or `good-warn/`), `bad-objects/` (or `bad/`), and `content/`
  - GitHub archive wrapper folders (e.g. `fixtures-1.1.1/`)
  - Flat directories of fixture objects
- **`s3://`, `s3x://`, and `vfs:/` URIs:** Opened read-only via `CliPathResolver` and `VirtualFileSystem`.

> **Windows Note (CRLF):** If you run `gocfl test` against a local directory on Windows that was checked out with Git `core.autocrlf=true`, `TestCommand` prints a warning because CRLF line endings break SHA-512 checksums. For byte-exact reference runs on Windows, pass the GitHub `.zip` URL directly or use a `.zip` archive.

---

## Test Suites

- **`validation` (`good`):** Must report no `E*` error diagnostics (warnings allowed).
- **`validation` (`warn`):** Must report no `E*` error diagnostics and must report every expected `Wxxx` code prefixed in the fixture folder name.
- **`validation` (`bad`):** Must report every expected `Exxx` code prefixed in the fixture folder name (even when `inventory.json` is missing or cannot be deserialized).
- **`content/create-and-extract`:** Creates a temporary storage root and OCFL object for each fixture under `content/`, adds `v1..vN` in numeric order, reloads the object, and extracts every version.
- **`content/reference-extract`:** Extracts all versions of matching reference objects under `good-objects/`/`objects/` (including `cf1 -> of1`).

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

### Run Official OCFL 1.1.1 Fixtures from GitHub (Recommended on Windows)

```powershell
.\gocfl-cli\run-cli.ps1 --log-level ERROR test https://github.com/OCFL/fixtures/archive/refs/tags/1.1.1.zip --report-md docs/tests/fixture-test-report.md
```

### Run Against a Local `.zip` Archive

```bash
gocfl test ./fixtures-1.1.1.zip --report-md fixture-report.md
```

### Filter a Single Fixture

```bash
gocfl test https://github.com/OCFL/fixtures/archive/refs/tags/1.1.1.zip -p minimal_one_version_one_file
```

### Latest Fixture Test Results

See [**`docs/tests/fixture-test-report.md`**](../../docs/tests/fixture-test-report.md) for the auto-generated report against `https://github.com/OCFL/fixtures/archive/refs/tags/1.1.1.zip` (**168 passed, 0 failed, 0 skipped** — including code-exact `E`/`W` diagnostic checks and 16 content tests).
