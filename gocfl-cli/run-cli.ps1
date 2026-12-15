<#
.SYNOPSIS
    Runs the gocfl-cli application.
.DESCRIPTION
    Compiles and executes the gocfl-cli shaded JAR.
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


$ModuleRoot = (Resolve-Path $PSScriptRoot).Path
$RepoRoot = (Resolve-Path "$PSScriptRoot\..").Path
$TargetDir = Join-Path $ModuleRoot "target"

# Locate the executable shaded JAR (exclude -sources and -javadoc jars)
function Get-GocflJar {
    param([string]$Target)
    $JarFiles = @(Get-ChildItem -Path $Target -Filter "gocfl-cli-*.jar" -ErrorAction SilentlyContinue | Where-Object {
        $_.Name -notmatch '-(sources|javadoc)\.jar$'
    })
    if ($JarFiles -and $JarFiles.Count -gt 0) {
        return $JarFiles[0].FullName
    }
    return $null
}

# Determine if rebuild is necessary based on git commit and source file timestamps
function Test-BuildRequired {
    param(
        [string]$Repo,
        [string]$Target,
        [string]$Jar
    )

    if (-not $Jar -or -not (Test-Path $Jar)) {
        return $true
    }

    $gitPropsPath = Join-Path $Target "classes\git.properties"
    if (-not (Test-Path $gitPropsPath)) {
        return $true
    }

    $jarItem = Get-Item $Jar
    $jarTime = $jarItem.LastWriteTimeUtc

    # Check Git commit ID if git is available
    $gitCmd = Get-Command "git" -ErrorAction SilentlyContinue
    if ($gitCmd) {
        Push-Location $Repo
        try {
            $insideGit = & git rev-parse --is-inside-work-tree 2>$null
            if ($LASTEXITCODE -eq 0 -and $insideGit -eq "true") {
                $builtCommit = $null
                Get-Content $gitPropsPath | ForEach-Object {
                    if ($_ -match '^git\.commit\.id\s*=\s*(.+)$') {
                        $builtCommit = $matches[1].Trim()
                    }
                }

                $currentHead = (& git rev-parse HEAD 2>$null)
                if ($LASTEXITCODE -eq 0 -and $builtCommit -and $currentHead -ne $builtCommit) {
                    return $true # Git HEAD has changed
                }
            }
        } finally {
            Pop-Location
        }
    }

    # Check if any pom.xml or source files have been modified after JAR was built
    $sourceFiles = Get-ChildItem -Path $Repo -Recurse -File -Include "*.java", "*.xml", "*.jte", "*.properties", "*.toml", "*.json" -ErrorAction SilentlyContinue | Where-Object {
        $_.FullName -notmatch '[\\/]target[\\/]' -and $_.FullName -notmatch '[\\/]\.git[\\/]' -and $_.FullName -notmatch '[\\/]\.idea[\\/]'
    }

    foreach ($file in $sourceFiles) {
        if ($file.LastWriteTimeUtc -gt $jarTime) {
            return $true # A source file was modified after the JAR build
        }
    }

    return $false
}

$JarPath = Get-GocflJar -Target $TargetDir
$needsBuild = Test-BuildRequired -Repo $RepoRoot -Target $TargetDir -Jar $JarPath

if ($needsBuild) {
    Write-Host "Building gocfl-cli..." -ForegroundColor Cyan
    $mvnw = Join-Path $RepoRoot "mvnw.cmd"
    if (-not (Test-Path $mvnw)) {
        $mvnw = "mvn"
    }
    Push-Location $RepoRoot
    try {
        & $mvnw package -am -pl :gocfl-cli -DskipTests "-Dmaven.javadoc.skip=true"
        $buildExitCode = $LASTEXITCODE
    } finally {
        Pop-Location
    }
    if ($buildExitCode -ne 0) {
        Write-Error "Failed to build gocfl-cli."
        exit $buildExitCode
    }
    $JarPath = Get-GocflJar -Target $TargetDir
} else {
    Write-Host "gocfl-cli is up to date. Skipping build." -ForegroundColor DarkGray
}

if (-not $JarPath -or -not (Test-Path $JarPath)) {
    Write-Error "Could not find built gocfl-cli JAR in $TargetDir"
    exit 1
}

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

if ($args) {
    & $javaCmd -jar $JarPath @args
} else {
    & $javaCmd -jar $JarPath
}

exit $LASTEXITCODE
