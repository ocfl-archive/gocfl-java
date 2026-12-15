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
package org.objectspace.gocfl.extensions.indexer;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.objectspace.indexer.model.ResultV2;

import java.util.Objects;

/**
 * Line entry for the indexer metadata JSONL stream.
 *
 * @author Juergen Enge
 */
public class IndexerLine {

    @JsonProperty("path")
    private String path;

    @JsonProperty("indexer")
    private ResultV2 indexer;

    public IndexerLine() {
    }

    public IndexerLine(String path, ResultV2 indexer) {
        this.path = path;
        this.indexer = indexer;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public ResultV2 getIndexer() {
        return indexer;
    }

    public void setIndexer(ResultV2 indexer) {
        this.indexer = indexer;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        IndexerLine that = (IndexerLine) o;
        return Objects.equals(path, that.path) &&
                Objects.equals(indexer, that.indexer);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, indexer);
    }

    @Override
    public String toString() {
        return "IndexerLine{" +
                "path='" + path + '\'' +
                ", indexer=" + indexer +
                '}';
    }
}
