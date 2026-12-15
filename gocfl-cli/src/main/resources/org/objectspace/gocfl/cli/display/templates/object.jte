@import org.objectspace.gocfl.cli.display.model.ObjectModel
@import org.objectspace.gocfl.cli.display.model.VersionInfoModel
@import org.objectspace.gocfl.cli.display.model.AreaStatModel
@import org.objectspace.gocfl.cli.display.DisplayUtils
@param ObjectModel model
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <title>OCFL Object - ${model.id()}</title>
    <link href="../../static/css/interface.css" rel="stylesheet" type="text/css" />
    <link href="../../static/css/tabulator.min.css" rel="stylesheet" type="text/css" />
    <script type="text/javascript" src="../../static/js/tabulator.min.js"></script>
    <link rel="icon" type="image/x-icon" href="../../static/favicon.ico">
</head>
<body>
<div class="main-container">
    <div class="main-header">
        <div class="container-fluid">
            <div class="row align-items-center">
                <div class="col-md-8">
                    <h1 class="main-title">OCFL Object: ${model.id()}</h1>
                    <p class="main-subtitle">${model.storageroot()}</p>
                </div>
                <div class="col-md-4 text-md-end mt-3 mt-md-0">
                    <a href="${DisplayUtils.pathEscape(model.id())}/manifest" class="btn btn-outline-primary btn-sm me-2">Manifest</a>
                    <a href="${DisplayUtils.pathEscape(model.id())}/report" target="_blank" class="btn btn-outline-secondary btn-sm me-2">Report</a>
                    <a href="../../" class="btn btn-outline-secondary btn-sm">Storage Root</a>
                </div>
            </div>
        </div>
    </div>

    <div class="content-body">
        <div class="container-fluid">
            <!-- Stats Row -->
            <div class="row g-3 mb-4">
                <div class="col-6 col-md-3">
                    <div class="card stat-card p-3">
                        <div class="text-muted small">Total Files (Head)</div>
                        <div class="fs-4 fw-bold">${model.numFiles()}</div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card stat-card p-3">
                        <div class="text-muted small">Unique Stored Files</div>
                        <div class="fs-4 fw-bold">${model.differentFiles()}</div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card stat-card p-3">
                        <div class="text-muted small">Total Size</div>
                        <div class="fs-4 fw-bold">${model.sizeStr()}</div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card stat-card p-3">
                        <div class="text-muted small">Versions</div>
                        <div class="fs-4 fw-bold">${model.versions().size()}</div>
                    </div>
                </div>
            </div>

            <!-- Versions Card -->
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">Object Versions</h5>
                </div>
                <div class="card-body">
                    <div id="versions-table"></div>
                </div>
            </div>

            <!-- Content Area / Technical Stats -->
            @if(model.areaStats() != null && !model.areaStats().isEmpty())
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">Content Areas & Extensions</h5>
                </div>
                <div class="card-body">
                    <div class="table-responsive">
                        <table class="table table-sm table-striped">
                            <thead>
                                <tr>
                                    <th>Area</th>
                                    <th>Files</th>
                                    <th>Size</th>
                                    <th>MIME Types</th>
                                    <th>PRONOM IDs</th>
                                </tr>
                            </thead>
                            <tbody>
                            @for(AreaStatModel area : model.areaStats())
                                <tr>
                                    <td><strong>${area.area()}</strong></td>
                                    <td>${area.files()}</td>
                                    <td>${area.sizeStr()}</td>
                                    <td>${area.mimeCount()}</td>
                                    <td>${area.pronomCount()}</td>
                                </tr>
                            @endfor
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
            @endif

            <!-- MIME Types & PRONOM Distribution -->
            <div class="row g-4 mb-4">
                @if(model.mimeTypes() != null && !model.mimeTypes().isEmpty())
                <div class="col-md-6">
                    <div class="card h-100">
                        <div class="card-header bg-white">
                            <h5 class="card-title mb-0">MIME Types Distribution</h5>
                        </div>
                        <div class="card-body p-0">
                            <div class="table-responsive" style="max-height: 250px;">
                                <table class="table table-sm table-hover mb-0">
                                    <thead>
                                        <tr>
                                            <th>MIME Type</th>
                                            <th class="text-end">Count</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                    @for(var entry : model.mimeTypes().entrySet())
                                        <tr>
                                            <td><code>${entry.getKey()}</code></td>
                                            <td class="text-end">${entry.getValue()}</td>
                                        </tr>
                                    @endfor
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
                @endif

                @if(model.pronoms() != null && !model.pronoms().isEmpty())
                <div class="col-md-6">
                    <div class="card h-100">
                        <div class="card-header bg-white">
                            <h5 class="card-title mb-0">PRONOM Formats</h5>
                        </div>
                        <div class="card-body p-0">
                            <div class="table-responsive" style="max-height: 250px;">
                                <table class="table table-sm table-hover mb-0">
                                    <thead>
                                        <tr>
                                            <th>PRONOM</th>
                                            <th class="text-end">Count</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                    @for(var entry : model.pronoms().entrySet())
                                        <tr>
                                            <td><span class="badge bg-light text-dark">${entry.getKey()}</span></td>
                                            <td class="text-end">${entry.getValue()}</td>
                                        </tr>
                                    @endfor
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
                @endif
            </div>

        </div>
    </div>
</div>

<script type="text/javascript">
    var versionData = [
        @for(var entry : model.versions().entrySet())
        {
            version: "${entry.getKey()}",
            created: "${entry.getValue().created()}",
            message: "${entry.getValue().message()}",
            user: "${entry.getValue().formattedUser()}",
            files: ${entry.getValue().numFiles()},
            size: "${entry.getValue().sizeStr()}",
            version_encoded: "${DisplayUtils.pathEscape(entry.getKey())}",
            id_encoded: "${DisplayUtils.pathEscape(model.id())}"
        },
        @endfor
    ];

    var table = new Tabulator("#versions-table", {
        data: versionData,
        layout: "fitColumns",
        columns: [
            {
                title: "Version",
                field: "version",
                width: 120,
                formatter: function(cell) {
                    var d = cell.getRow().getData();
                    return "<a href='" + d.id_encoded + "/version/" + d.version_encoded + "' class='fw-bold text-decoration-none'>" + cell.getValue() + "</a>";
                },
                sorter: "string"
            },
            { title: "Created", field: "created", width: 220, sorter: "string" },
            { title: "Message", field: "message", sorter: "string" },
            { title: "User", field: "user", width: 220, sorter: "string" },
            { title: "Files", field: "files", width: 100, hozAlign: "right", sorter: "number" },
            { title: "Size", field: "size", width: 120, hozAlign: "right", sorter: "string" }
        ]
    });
</script>
</body>
</html>
