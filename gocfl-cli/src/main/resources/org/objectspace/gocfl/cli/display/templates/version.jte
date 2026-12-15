@import org.objectspace.gocfl.cli.display.model.VersionModel
@import org.objectspace.gocfl.cli.display.model.FileStatusModel
@import org.objectspace.gocfl.cli.display.DisplayUtils
@param VersionModel model
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <title>Version ${model.version()} - ${model.id()}</title>
    <link href="../../../../static/css/interface.css" rel="stylesheet" type="text/css" />
    <link href="../../../../static/css/tabulator.min.css" rel="stylesheet" type="text/css" />
    <script type="text/javascript" src="../../../../static/js/tabulator.min.js"></script>
    <link rel="icon" type="image/x-icon" href="../../../../static/favicon.ico">
</head>
<body>
<div class="main-container">
    <div class="main-header">
        <div class="container-fluid">
            <div class="row align-items-center">
                <div class="col-md-8">
                    <h1 class="main-title">Version: ${model.version()}</h1>
                    <p class="main-subtitle">${model.id()} (${model.storageroot()})</p>
                </div>
                <div class="col-md-4 text-md-end mt-3 mt-md-0">
                    <a href="../../${DisplayUtils.pathEscape(model.id())}" class="btn btn-outline-primary btn-sm me-2">Overview</a>
                    <a href="../../../../" class="btn btn-outline-secondary btn-sm">Storage Root</a>
                </div>
            </div>
        </div>
    </div>

    <div class="content-body">
        <div class="container-fluid">
            <div class="card mb-4">
                <div class="card-header bg-white d-flex justify-content-between align-items-center">
                    <h5 class="card-title mb-0">Files in ${model.version()} (${model.files().size()})</h5>
                </div>
                <div class="card-body">
                    <div id="version-files-table"></div>
                </div>
            </div>
        </div>
    </div>
</div>

<script type="text/javascript">
    var filesData = [
        @for(FileStatusModel file : model.files())
        {
            name: "${file.name()}",
            checksum: "${file.checksum()}",
            status: "${file.status()}",
            pronom: "${file.safePronom()}",
            mimetype: "${file.safeMimetype()}",
            size: "${file.sizeStr()}",
            size_raw: ${file.size()},
            id_encoded: "${DisplayUtils.pathEscape(model.id())}",
            version_encoded: "${DisplayUtils.pathEscape(model.version())}",
            name_encoded: "${DisplayUtils.pathEscape(file.name())}",
            checksum_encoded: "${DisplayUtils.pathEscape(file.checksum())}"
        },
        @endfor
    ];

    var table = new Tabulator("#version-files-table", {
        data: filesData,
        layout: "fitColumns",
        pagination: "local",
        paginationSize: 20,
        paginationSizeSelector: [10, 20, 50, 100],
        columns: [
            {
                title: "File Path",
                field: "name",
                formatter: function(cell) {
                    var d = cell.getRow().getData();
                    return "<a href='../../detail/" + d.checksum_encoded + "/" + d.name_encoded + "' class='fw-bold text-decoration-none'>" + cell.getValue() + "</a>";
                },
                headerFilter: "input",
                sorter: "string"
            },
            {
                title: "Status",
                field: "status",
                width: 120,
                formatter: function(cell) {
                    var val = cell.getValue();
                    var badgeClass = "bg-secondary";
                    if (val === "NEW") badgeClass = "bg-success";
                    else if (val === "UPDATED") badgeClass = "bg-primary";
                    else if (val === "DELETED") badgeClass = "bg-danger";
                    else if (val === "UNCHANGED") badgeClass = "bg-light text-dark border";
                    return "<span class='badge " + badgeClass + "'>" + val + "</span>";
                },
                headerFilter: "input",
                sorter: "string"
            },
            { title: "MIME Type", field: "mimetype", width: 200, headerFilter: "input", sorter: "string" },
            { title: "PRONOM", field: "pronom", width: 140, headerFilter: "input", sorter: "string" },
            { title: "Size", field: "size", width: 120, hozAlign: "right", sorter: "number", sorterParams: { alignEmptyValues: "bottom" } },
            {
                title: "Action",
                width: 120,
                hozAlign: "center",
                formatter: function(cell) {
                    var d = cell.getRow().getData();
                    return "<a href='../../download/" + d.version_encoded + "/" + d.name_encoded + "' class='btn btn-sm btn-outline-primary py-0 px-2'>Download</a>";
                }
            }
        ]
    });
</script>
</body>
</html>
