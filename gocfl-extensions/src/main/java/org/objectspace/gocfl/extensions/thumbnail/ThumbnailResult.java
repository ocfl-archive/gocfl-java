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
package org.objectspace.gocfl.extensions.thumbnail;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

/**
 * Metadata record for a generated thumbnail file.
 *
 * @author Juergen Enge
 */
public class ThumbnailResult {

    @JsonProperty("file")
    private String file;

    @JsonProperty("width")
    private int width;

    @JsonProperty("height")
    private int height;

    @JsonProperty("duration")
    private double duration;

    public ThumbnailResult() {
    }

    public ThumbnailResult(String file, int width, int height, double duration) {
        this.file = file;
        this.width = width;
        this.height = height;
        this.duration = duration;
    }

    public String getFile() {
        return file;
    }

    public void setFile(String file) {
        this.file = file;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public double getDuration() {
        return duration;
    }

    public void setDuration(double duration) {
        this.duration = duration;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ThumbnailResult that = (ThumbnailResult) o;
        return width == that.width &&
                height == that.height &&
                Double.compare(that.duration, duration) == 0 &&
                Objects.equals(file, that.file);
    }

    @Override
    public int hashCode() {
        return Objects.hash(file, width, height, duration);
    }

    @Override
    public String toString() {
        return "ThumbnailResult{" +
                "file='" + file + '\'' +
                ", width=" + width +
                ", height=" + height +
                ", duration=" + duration +
                '}';
    }
}
