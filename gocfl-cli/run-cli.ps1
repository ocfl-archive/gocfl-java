<#
.SYNOPSIS
    Runs the gocfl-cli application.
.DESCRIPTION
    Executes the gocfl-cli shaded JAR or builds it if not yet present.
    All arguments are passed directly to the gocfl command-line interface.
.EXAMPLE
    .\run-cli.ps1 --help
    .\run-cli.ps1 init /path/to/repo
    .\run-cli.ps1 validate /path/to/repo
#>

# Copyright 2026 University Library Basel
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

[CmdletBinding()]
param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$CliArgs
)

$ModuleRoot = (Resolve-Path $PSScriptRoot).Path
$RepoRoot = (Resolve-Path "$PSScriptRoot\..").Path
$TargetDir = Join-Path $ModuleRoot "target"

# Locate the executable shaded JAR (exclude -sources and -javadoc jars)
$JarFiles = @(Get-ChildItem -Path $TargetDir -Filter "gocfl-cli-*.jar" -ErrorAction SilentlyContinue | Where-Object {
    $_.Name -notmatch '-(sources|javadoc)\.jar$'
})

if (-not $JarFiles -or $JarFiles.Count -eq 0 -or $env:GOCFL_REBUILD -eq "1") {
    Write-Host "Building gocfl-cli..." -ForegroundColor Cyan
    $mvnw = Join-Path $RepoRoot "mvnw.cmd"
    if (-not (Test-Path $mvnw)) {
        $mvnw = "mvn"
    }
    & $mvnw -f (Join-Path $RepoRoot "pom.xml") package -pl gocfl-cli -DskipTests
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Failed to build gocfl-cli."
        exit $LASTEXITCODE
    }
    $JarFiles = @(Get-ChildItem -Path $TargetDir -Filter "gocfl-cli-*.jar" -ErrorAction SilentlyContinue | Where-Object {
        $_.Name -notmatch '-(sources|javadoc)\.jar$'
    })
    if (-not $JarFiles -or $JarFiles.Count -eq 0) {
        Write-Error "Could not find built gocfl-cli JAR in $TargetDir"
        exit 1
    }
}

$JarPath = $JarFiles[0].FullName

# Check for java executable
$javaCmd = Get-Command "java" -ErrorAction SilentlyContinue
if (-not $javaCmd) {
    if ($env:JAVA_HOME) {
        $javaCmd = Join-Path $env:JAVA_HOME "bin\java.exe"
    } else {
        Write-Error "Java runtime (java) was not found in PATH or JAVA_HOME."
        exit 1
    }
} else {
    $javaCmd = "java"
}

if ($CliArgs) {
    & $javaCmd -jar $JarPath @CliArgs
} else {
    & $javaCmd -jar $JarPath
}

exit $LASTEXITCODE
