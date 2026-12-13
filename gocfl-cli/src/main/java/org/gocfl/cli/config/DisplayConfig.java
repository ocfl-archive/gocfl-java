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
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration options for the {@code display} command.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DisplayConfig {

    @JsonAlias({"addr", "Addr"})
    private String addr = "localhost:80";

    @JsonAlias({"addrext", "AddrExt", "external_addr", "ExternalAddr"})
    private String addrExt = "https://localhost:80/";

    @JsonAlias({"templates", "Templates"})
    private String templates = "";

    @JsonAlias({"obfuscate", "Obfuscate"})
    private boolean obfuscate = false;

    @JsonAlias({"report", "Report"})
    private String report = "";

    @JsonAlias({"id", "Id", "ID"})
    private String id = "";

    @JsonAlias({"reportareas", "ReportAreas", "report_areas"})
    @JsonDeserialize(using = StringListDeserializer.class)
    private List<String> reportAreas = new ArrayList<>();

    public DisplayConfig() {}

    public String getAddr() {
        return addr;
    }

    public void setAddr(String addr) {
        this.addr = addr;
    }

    public String getAddrExt() {
        return addrExt;
    }

    public void setAddrExt(String addrExt) {
        this.addrExt = addrExt;
    }

    public String getTemplates() {
        return templates;
    }

    public void setTemplates(String templates) {
        this.templates = templates;
    }

    public boolean isObfuscate() {
        return obfuscate;
    }

    public void setObfuscate(boolean obfuscate) {
        this.obfuscate = obfuscate;
    }

    public String getReport() {
        return report;
    }

    public void setReport(String report) {
        this.report = report;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public List<String> getReportAreas() {
        return reportAreas;
    }

    public void setReportAreas(List<String> reportAreas) {
        this.reportAreas = reportAreas;
    }
}
