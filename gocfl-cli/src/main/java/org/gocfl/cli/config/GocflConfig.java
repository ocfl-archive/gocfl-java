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
package org.gocfl.cli.config;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.HashMap;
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

    @JsonAlias({"defaultarea", "DefaultArea", "default_area"})
    private String defaultArea = "content";

    @JsonAlias({"lazyextensionconfig", "LazyExtensionConfig", "lazy_extension_config"})
    private boolean lazyExtensionConfig = false;

    @JsonAlias({"log", "Log"})
    private LogConfig log = new LogConfig();

    @JsonAlias({"loglevel", "LogLevel", "log_level"})
    public void setLogLevel(String level) {
        if (this.log == null) {
            this.log = new LogConfig();
        }
        this.log.setLevel(level);
    }

    @JsonAlias({"logfile", "LogFile", "log_file"})
    public void setLogFile(String file) {
        if (this.log == null) {
            this.log = new LogConfig();
        }
        this.log.setFile(file);
    }

    @JsonAlias({"s3", "S3"})
    private S3Config s3 = new S3Config();

    @JsonAlias({"aes", "AES"})
    private AesConfig aes = new AesConfig();

    @JsonAlias({"test", "Test"})
    private TestConfig test = new TestConfig();

    @JsonAlias({"init", "Init"})
    private InitConfig init = new InitConfig();

    @JsonAlias({"add", "Add"})
    private AddConfig add = new AddConfig();

    @JsonAlias({"update", "Update"})
    private UpdateConfig update = new UpdateConfig();

    @JsonAlias({"display", "Display"})
    private DisplayConfig display = new DisplayConfig();

    @JsonAlias({"extract", "Extract"})
    private ExtractConfig extract = new ExtractConfig();

    @JsonAlias({"extractmeta", "ExtractMeta", "extract_meta"})
    private ExtractMetaConfig extractMeta = new ExtractMetaConfig();

    @JsonAlias({"stat", "Stat"})
    private StatConfig stat = new StatConfig();

    @JsonAlias({"validate", "Validate"})
    private ValidateConfig validate = new ValidateConfig();

    @JsonAlias({"initconfig", "InitConfig", "init_config"})
    private InitConfigConfig initConfig = new InitConfigConfig();

    @JsonAlias({"extension", "Extension", "extensions", "Extensions"})
    private Map<String, Object> extension = new HashMap<>();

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
