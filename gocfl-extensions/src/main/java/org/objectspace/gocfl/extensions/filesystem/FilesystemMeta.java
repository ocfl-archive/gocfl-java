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
package org.objectspace.gocfl.extensions.filesystem;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Objects;

/**
 * Metadata record for a filesystem entity preserved in OCFL objects.
 *
 * @author Juergen Enge
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FilesystemMeta {

    @JsonProperty("aTime")
    private String aTime;

    @JsonProperty("mTime")
    private String mTime;

    @JsonProperty("cTime")
    private String cTime;

    @JsonProperty("attr")
    private String attr;

    @JsonProperty("symlink")
    private String symlink;

    @JsonProperty("os")
    private String os = System.getProperty("os.name", "unknown");

    @JsonProperty("sysStat")
    private Object sysStat;

    @JsonProperty("stateVersion")
    private String stateVersion = "v1";

    @JsonProperty("size")
    private long size;

    public FilesystemMeta() {
        String now = Instant.now().toString();
        this.aTime = now;
        this.mTime = now;
        this.cTime = now;
    }

    public String getATime() {
        return aTime;
    }

    public void setATime(String aTime) {
        this.aTime = aTime;
    }

    public void setATime(Instant aTime) {
        this.aTime = aTime != null ? aTime.toString() : null;
    }

    public String getMTime() {
        return mTime;
    }

    public void setMTime(String mTime) {
        this.mTime = mTime;
    }

    public void setMTime(Instant mTime) {
        this.mTime = mTime != null ? mTime.toString() : null;
    }

    public String getCTime() {
        return cTime;
    }

    public void setCTime(String cTime) {
        this.cTime = cTime;
    }

    public void setCTime(Instant cTime) {
        this.cTime = cTime != null ? cTime.toString() : null;
    }

    public String getAttr() {
        return attr;
    }

    public void setAttr(String attr) {
        this.attr = attr;
    }

    public String getSymlink() {
        return symlink;
    }

    public void setSymlink(String symlink) {
        this.symlink = symlink;
    }

    public String getOs() {
        return os;
    }

    public void setOs(String os) {
        this.os = os;
    }

    public Object getSysStat() {
        return sysStat;
    }

    public void setSysStat(Object sysStat) {
        this.sysStat = sysStat;
    }

    public String getStateVersion() {
        return stateVersion;
    }

    public void setStateVersion(String stateVersion) {
        this.stateVersion = stateVersion;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FilesystemMeta that = (FilesystemMeta) o;
        return size == that.size &&
                Objects.equals(aTime, that.aTime) &&
                Objects.equals(mTime, that.mTime) &&
                Objects.equals(cTime, that.cTime) &&
                Objects.equals(attr, that.attr) &&
                Objects.equals(symlink, that.symlink) &&
                Objects.equals(os, that.os) &&
                Objects.equals(sysStat, that.sysStat) &&
                Objects.equals(stateVersion, that.stateVersion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(aTime, mTime, cTime, attr, symlink, os, sysStat, stateVersion, size);
    }

    @Override
    public String toString() {
        return "FilesystemMeta{" +
                "aTime='" + aTime + '\'' +
                ", mTime='" + mTime + '\'' +
                ", cTime='" + cTime + '\'' +
                ", attr='" + attr + '\'' +
                ", symlink='" + symlink + '\'' +
                ", os='" + os + '\'' +
                ", stateVersion='" + stateVersion + '\'' +
                ", size=" + size +
                '}';
    }
}
