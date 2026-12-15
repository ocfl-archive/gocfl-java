@import org.objectspace.gocfl.cli.display.model.ManifestModel
@import org.objectspace.gocfl.cli.display.model.FileInfoModel
@import org.objectspace.gocfl.cli.display.DisplayUtils
@param ManifestModel model
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <title>Manifest - ${model.id()}</title>
    <link href="../../../static/css/interface.css" rel="stylesheet" type="text/css" />
    <link href="../../../static/css/tabulator.min.css" rel="stylesheet" type="text/css" />
    <script type="text/javascript" src="../../../static/js/tabulator.min.js"></script>
    <link rel="icon" type="image/x-icon" href="../../../static/favicon.ico">
</head>
<body>
<div class="main-container">
    <div class="main-header">
        <div class="container-fluid">
            <div class="row align-items-center">
                <div class="col-md-8">
                    <h1 class="main-title">Object Manifest</h1>
                    <p class="main-subtitle">${model.id()} (${model.storageroot()})</p>
                </div>
                <div class="col-md-4 text-md-end mt-3 mt-md-0">
                    <a href="../${DisplayUtils.pathEscape(model.id())}" class="btn btn-outline-primary btn-sm me-2">Overview</a>
                    <a href="../../../" class="btn btn-outline-secondary btn-sm">Storage Root</a>
                </div>
            </div>
        </div>
    </div>

    <div class="content-body">
        <div class="container-fluid">
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">Manifest Files (${model.files().size()})</h5>
                </div>
                <div class="card-body">
                    <div id="manifest-table"></div>
                </div>
            </div>
        </div>
    </div>
</div>

<script type="text/javascript">
    var filesData = [
        @for(FileInfoModel file : model.files())
        {
            name: "${file.name()}",
            checksum: "${file.checksum()}",
            pronom: "${file.safePronom()}",
            mimetype: "${file.safeMimetype()}",
            size: "${file.sizeStr()}",
            size_raw: ${file.size()},
            id_encoded: "${DisplayUtils.pathEscape(model.id())}",
            name_encoded: "${DisplayUtils.pathEscape(file.name())}",
            checksum_encoded: "${DisplayUtils.pathEscape(file.checksum())}"
        },
        @endfor
    ];

    var table = new Tabulator("#manifest-table", {
        data: filesData,
        layout: "fitColumns",
        pagination: "local",
        paginationSize: 20,
        paginationSizeSelector: [10, 20, 50, 100],
        columns: [
            {
                title: "Path in Storage",
                field: "name",
                formatter: function(cell) {
                    var d = cell.getRow().getData();
                    return "<a href='detail/" + d.checksum_encoded + "/" + d.name_encoded + "' class='fw-bold text-decoration-none'>" + cell.getValue() + "</a>";
                },
                headerFilter: "input",
                sorter: "string"
            },
            { title: "MIME Type", field: "mimetype", width: 200, headerFilter: "input", sorter: "string" },
            { title: "PRONOM", field: "pronom", width: 140, headerFilter: "input", sorter: "string" },
            { title: "Size", field: "size", width: 120, hozAlign: "right", sorter: "number", sorterParams: { alignEmptyValues: "bottom" } },
            {
                title: "Checksum",
                field: "checksum",
                width: 250,
                formatter: function(cell) {
                    return "<code class='small text-muted'>" + cell.getValue() + "</code>";
                },
                headerFilter: "input",
                sorter: "string"
            },
            {
                title: "Action",
                width: 100,
                hozAlign: "center",
                formatter: function(cell) {
                    var d = cell.getRow().getData();
                    return "<a href='raw/" + d.checksum_encoded + "/" + d.name_encoded + "' target='_blank' class='btn btn-sm btn-outline-secondary py-0 px-2'>Raw</a>";
                }
            }
        ]
    });
</script>
</body>
</html>
