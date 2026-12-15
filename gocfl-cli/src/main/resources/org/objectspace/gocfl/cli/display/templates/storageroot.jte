@import org.objectspace.gocfl.cli.display.model.StorageRootModel
@import org.objectspace.gocfl.cli.display.DisplayUtils
@param StorageRootModel model
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <title>${model.title()}</title>
    <link href="static/css/interface.css" rel="stylesheet" type="text/css" />
    <link href="static/css/tabulator.min.css" rel="stylesheet" type="text/css" />
    <script type="text/javascript" src="static/js/tabulator.min.js"></script>
    <link rel="icon" type="image/x-icon" href="static/favicon.ico">
</head>
<body>
<div class="main-container">
    <div class="main-header">
        <div class="container-fluid">
            <div class="row align-items-center">
                <div class="col-8">
                    <h1 class="main-title">GOCFL - ${model.title()}</h1>
                    <p class="main-subtitle">${model.storageroot()}</p>
                </div>
            </div>
        </div>
    </div>

    <div class="content-body">
        <div class="container-fluid">
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">Storage Root Objects</h5>
                </div>
                <div class="card-body">
                    <div id="objects-table"></div>
                </div>
            </div>
        </div>
    </div>
</div>

<script type="text/javascript">
    var tableData = [
        @for(String folder : model.folders())
        {
            folder: "${folder}",
            folder_encoded: "${DisplayUtils.pathEscape(folder)}"
        }@if(!folder.equals(model.folders().get(model.folders().size() - 1))),@endif
        @endfor
    ];

    var table = new Tabulator("#objects-table", {
        data: tableData,
        layout: "fitColumns",
        pagination: "local",
        paginationSize: 20,
        paginationSizeSelector: [10, 20, 50, 100],
        columns: [
            {
                title: "Object Folder",
                field: "folder",
                formatter: function(cell) {
                    var data = cell.getRow().getData();
                    return "<a href='object/folder/" + data.folder_encoded + "' class='text-decoration-none fw-bold'>" + cell.getValue() + "</a>";
                },
                headerFilter: "input",
                sorter: "string"
            }
        ]
    });
</script>
</body>
</html>
