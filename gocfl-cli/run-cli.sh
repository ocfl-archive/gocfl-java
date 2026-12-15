#!/usr/bin/env bash
#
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
#

set -e

MODULE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$MODULE_DIR/.." && pwd)"
TARGET_DIR="$MODULE_DIR/target"

# Normalize JAVA_HOME if set as Windows path in Cygwin/MSYS/WSL
if [ -n "$JAVA_HOME" ] && [ ! -d "$JAVA_HOME" ]; then
    if command -v cygpath >/dev/null 2>&1; then
        export JAVA_HOME="$(cygpath -u "$JAVA_HOME")"
    elif command -v wslpath >/dev/null 2>&1; then
        export JAVA_HOME="$(wslpath -u "$JAVA_HOME" 2>/dev/null || echo "$JAVA_HOME")"
    fi
fi

# Find executable shaded JAR (exclude -sources and -javadoc jars)
find_jar() {
    if [ -d "$TARGET_DIR" ]; then
        for jar in "$TARGET_DIR"/gocfl-cli-*.jar; do
            if [ -f "$jar" ] && [[ ! "$jar" =~ -(sources|javadoc)\.jar$ ]]; then
                echo "$jar"
                return 0
            fi
        done
    fi
    return 1
}

# Determine if rebuild is necessary based on git commit and source file timestamps
is_build_required() {
    local jar
    jar="$(find_jar || true)"
    if [ -z "$jar" ] || [ ! -f "$jar" ]; then
        return 0 # Rebuild needed
    fi

    local git_props="$TARGET_DIR/classes/git.properties"
    if [ ! -f "$git_props" ]; then
        return 0 # Rebuild needed
    fi

    # Check git commit if git is available
    if command -v git >/dev/null 2>&1 && (cd "$REPO_ROOT" && git rev-parse --is-inside-work-tree >/dev/null 2>&1); then
        local built_commit
        built_commit="$(grep -E '^git\.commit\.id=' "$git_props" 2>/dev/null | head -n 1 | cut -d'=' -f2- | tr -d '\r\n')"
        local current_head
        current_head="$(cd "$REPO_ROOT" && git rev-parse HEAD 2>/dev/null || true)"
        if [ -n "$built_commit" ] && [ -n "$current_head" ] && [ "$current_head" != "$built_commit" ]; then
            return 0 # Commit changed, rebuild needed
        fi
    fi

    # Check if any source files are newer than the JAR
    local newer_files
    newer_files="$(find "$REPO_ROOT" -type f \( -name "*.java" -o -name "*.xml" -o -name "*.jte" -o -name "*.properties" -o -name "*.toml" -o -name "*.json" \) \
        ! -path "*/target/*" ! -path "*/.git/*" ! -path "*/.idea/*" -newer "$jar" 2>/dev/null | head -n 1 || true)"

    if [ -n "$newer_files" ]; then
        return 0 # Source files modified after JAR creation
    fi

    return 1 # Up to date, no build needed
}

if is_build_required; then
    echo "Building gocfl-cli..."
    MVNW="$REPO_ROOT/mvnw"
    if [ ! -x "$MVNW" ]; then
        if [ -f "$MVNW" ]; then
            chmod +x "$MVNW" 2>/dev/null || true
        else
            MVNW="mvn"
        fi
    fi
    (cd "$REPO_ROOT" && "$MVNW" package -am -pl :gocfl-cli -DskipTests -Dmaven.javadoc.skip=true)
else
    echo "gocfl-cli is up to date. Skipping build."
fi

JAR_PATH="$(find_jar || true)"
if [ -z "$JAR_PATH" ] || [ ! -f "$JAR_PATH" ]; then
    echo "Error: Could not find built gocfl-cli JAR in $TARGET_DIR" >&2
    exit 1
fi

# Determine java binary
JAVA_CMD=""
if command -v java >/dev/null 2>&1; then
    JAVA_CMD="java"
elif command -v java.exe >/dev/null 2>&1; then
    JAVA_CMD="java.exe"
elif [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
elif [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java.exe" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java.exe"
elif [ -n "$JAVA_HOME" ] && [ -f "$JAVA_HOME/bin/java.exe" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java.exe"
else
    echo "Error: Java runtime (java) was not found in PATH or JAVA_HOME." >&2
    exit 1
fi

EXEC_JAR="$JAR_PATH"
if [[ "$JAVA_CMD" == *.exe ]]; then
    if command -v wslpath >/dev/null 2>&1; then
        EXEC_JAR="$(wslpath -w "$JAR_PATH")"
    elif command -v cygpath >/dev/null 2>&1; then
        EXEC_JAR="$(cygpath -w "$JAR_PATH")"
    fi
fi

exec "$JAVA_CMD" -jar "$EXEC_JAR" "$@"
