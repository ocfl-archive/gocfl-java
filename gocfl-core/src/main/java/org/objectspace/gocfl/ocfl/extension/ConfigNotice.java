/*
 * Copyright 2026 University Library Basel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.objectspace.gocfl.ocfl.extension;

import java.util.Objects;

/**
 * Structured diagnostic notice emitted during extension {@code initConfig} or {@code autoconfig}.
 *
 * @param level     severity level ({@link NoticeLevel#INFO}, {@link NoticeLevel#WARNING}, or {@link NoticeLevel#ERROR})
 * @param component affected sub-component (e.g. {@code "tika"}, {@code "droid"}, {@code "ffmpeg"}, {@code "imagemagick"})
 * @param message   human-readable summary of what happened
 * @param hint      optional actionable detail (e.g. missing binary name or expected signature file path)
 */
public record ConfigNotice(NoticeLevel level, String component, String message, String hint) {

    public ConfigNotice {
        level = level != null ? level : NoticeLevel.INFO;
        component = component != null ? component : "";
        message = message != null ? message : "";
        hint = hint != null ? hint : "";
    }

    public ConfigNotice(NoticeLevel level, String component, String message) {
        this(level, component, message, "");
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(level.getValue()).append(": ");
        if (!component.isBlank()) {
            sb.append('[').append(component).append("] ");
        }
        sb.append(message);
        if (!hint.isBlank()) {
            sb.append(" (").append(hint).append(')');
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ConfigNotice that)) return false;
        return level == that.level
                && Objects.equals(component, that.component)
                && Objects.equals(message, that.message)
                && Objects.equals(hint, that.hint);
    }
}
