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
package org.objectspace.gocfl.cli.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.objectspace.filesystem.config.VfsConfig;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Root GOCFL configuration object representing the contents of {@code gocfl.toml}.
 *
 * <p>Compatible with the Go configuration model in {@code github.com/ocfl-archive/gocfl-cli/config}.</p>
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GocflConfig {

    @JsonProperty("defaultarea")
    private String defaultArea = "content";

    @JsonProperty("lazyextensionconfig")
    private boolean lazyExtensionConfig = false;

    @JsonProperty("errortemplate")
    private String errorTemplate = "";

    @JsonProperty("errorconfig")
    private String errorConfig = "";

    @JsonProperty("accesslog")
    private String accessLog = "";

    @JsonProperty("autoconfig")
    private boolean autoconfig = false;

    @JsonProperty("log")
    private LogConfig log = new LogConfig();

    @JsonProperty("s3")
    private S3Config s3 = new S3Config();

    @JsonProperty("aes")
    private AesConfig aes = new AesConfig();

    @JsonProperty("test")
    private TestConfig test = new TestConfig();

    @JsonProperty("init")
    private InitConfig init = new InitConfig();

    @JsonProperty("add")
    private AddConfig add = new AddConfig();

    @JsonProperty("update")
    private UpdateConfig update = new UpdateConfig();

    @JsonProperty("display")
    private DisplayConfig display = new DisplayConfig();

    @JsonProperty("extract")
    private ExtractConfig extract = new ExtractConfig();

    @JsonProperty("extractmeta")
    private ExtractMetaConfig extractMeta = new ExtractMetaConfig();

    @JsonProperty("stat")
    private StatConfig stat = new StatConfig();

    @JsonProperty("validate")
    private ValidateConfig validate = new ValidateConfig();

    @JsonProperty("initconfig")
    private InitConfigConfig initConfig = new InitConfigConfig();

    @JsonProperty("extension")
    private Map<String, Object> extension = new HashMap<>();

    @JsonProperty("indexer")
    private Map<String, Object> indexer = new HashMap<>();

    @JsonProperty("thumbnail")
    private Map<String, Object> thumbnail = new HashMap<>();

    @JsonProperty("migration")
    private Map<String, Object> migration = new HashMap<>();

    @JsonProperty("vfs")
    private Map<String, VfsConfig.Entry> vfs = new LinkedHashMap<>();

    public GocflConfig() {}

    public String getDefaultArea() {
        return defaultArea;
    }

    public void setDefaultArea(String defaultArea) {
        this.defaultArea = defaultArea;
    }

    public boolean isLazyExtensionConfig() {
        return lazyExtensionConfig;
    }

    public void setLazyExtensionConfig(boolean lazyExtensionConfig) {
        this.lazyExtensionConfig = lazyExtensionConfig;
    }

    public String getErrorTemplate() {
        return errorTemplate;
    }

    public void setErrorTemplate(String errorTemplate) {
        this.errorTemplate = errorTemplate;
    }

    public String getErrorConfig() {
        return errorConfig;
    }

    public void setErrorConfig(String errorConfig) {
        this.errorConfig = errorConfig;
    }

    public String getAccessLog() {
        return accessLog;
    }

    public void setAccessLog(String accessLog) {
        this.accessLog = accessLog;
    }

    public boolean isAutoconfig() {
        return autoconfig;
    }

    public void setAutoconfig(boolean autoconfig) {
        this.autoconfig = autoconfig;
    }

    public LogConfig getLog() {
        return log;
    }

    public void setLog(LogConfig log) {
        this.log = log;
    }

    public S3Config getS3() {
        return s3;
    }

    public void setS3(S3Config s3) {
        this.s3 = s3;
    }

    public AesConfig getAes() {
        return aes;
    }

    public void setAes(AesConfig aes) {
        this.aes = aes;
    }

    public TestConfig getTest() {
        return test;
    }

    public void setTest(TestConfig test) {
        this.test = test;
    }

    public InitConfig getInit() {
        return init;
    }

    public void setInit(InitConfig init) {
        this.init = init;
    }

    public AddConfig getAdd() {
        return add;
    }

    public void setAdd(AddConfig add) {
        this.add = add;
    }

    public UpdateConfig getUpdate() {
        return update;
    }

    public void setUpdate(UpdateConfig update) {
        this.update = update;
    }

    public DisplayConfig getDisplay() {
        return display;
    }

    public void setDisplay(DisplayConfig display) {
        this.display = display;
    }

    public ExtractConfig getExtract() {
        return extract;
    }

    public void setExtract(ExtractConfig extract) {
        this.extract = extract;
    }

    public ExtractMetaConfig getExtractMeta() {
        return extractMeta;
    }

    public void setExtractMeta(ExtractMetaConfig extractMeta) {
        this.extractMeta = extractMeta;
    }

    public StatConfig getStat() {
        return stat;
    }

    public void setStat(StatConfig stat) {
        this.stat = stat;
    }

    public ValidateConfig getValidate() {
        return validate;
    }

    public void setValidate(ValidateConfig validate) {
        this.validate = validate;
    }

    public InitConfigConfig getInitConfig() {
        return initConfig;
    }

    public void setInitConfig(InitConfigConfig initConfig) {
        this.initConfig = initConfig;
    }

    public Map<String, Object> getExtension() {
        return extension;
    }

    public void setExtension(Map<String, Object> extension) {
        this.extension = extension;
    }

    public Map<String, Object> getIndexer() {
        return indexer;
    }

    public void setIndexer(Map<String, Object> indexer) {
        this.indexer = indexer;
    }

    public Map<String, Object> getThumbnail() {
        return thumbnail;
    }

    public void setThumbnail(Map<String, Object> thumbnail) {
        this.thumbnail = thumbnail;
    }

    public Map<String, Object> getMigration() {
        return migration;
    }

    public void setMigration(Map<String, Object> migration) {
        this.migration = migration;
    }

    public Map<String, VfsConfig.Entry> getVfs() {
        return vfs;
    }

    public void setVfs(Map<String, VfsConfig.Entry> vfs) {
        this.vfs = vfs != null ? vfs : new LinkedHashMap<>();
    }

    @Override
    public String toString() {
        return "GocflConfig{" +
                "defaultArea='" + defaultArea + '\'' +
                ", init=" + init +
                ", add=" + add +
                ", update=" + update +
                ", log=" + log +
                '}';
    }
}
