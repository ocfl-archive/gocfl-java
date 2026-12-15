@import org.objectspace.gocfl.cli.display.model.DetailModel
@import org.objectspace.gocfl.cli.display.model.ThumbnailInfoModel
@import org.objectspace.gocfl.cli.display.model.MigrationInfoModel
@import org.objectspace.gocfl.cli.display.DisplayUtils
@param DetailModel model
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <title>File Detail - ${model.name()}</title>
    <link href="${DisplayUtils.getRelativePathToRoot(model.name())}static/css/interface.css" rel="stylesheet" type="text/css" />
    <link rel="icon" type="image/x-icon" href="${DisplayUtils.getRelativePathToRoot(model.name())}static/favicon.ico">
</head>
<body>
<div class="main-container">
    <div class="main-header">
        <div class="container-fluid">
            <div class="row align-items-center">
                <div class="col-md-8">
                    <h1 class="main-title">File Details</h1>
                    <p class="main-subtitle">${model.name()} in ${model.id()}</p>
                </div>
                <div class="col-md-4 text-md-end mt-3 mt-md-0">
                    <a href="${DisplayUtils.getRelativePathToObject(model.name())}raw/${DisplayUtils.pathEscape(model.checksum())}/${DisplayUtils.pathEscape(model.name())}" target="_blank" class="btn btn-primary btn-sm me-2">Raw File</a>
                    <a href="${DisplayUtils.getRelativePathToObject(model.name())}${DisplayUtils.pathEscape(model.id())}" class="btn btn-outline-secondary btn-sm">Object Overview</a>
                </div>
            </div>
        </div>
    </div>

    <div class="content-body">
        <div class="container-fluid">
            <!-- Properties Card -->
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">File Metadata</h5>
                </div>
                <div class="card-body">
                    <table class="table table-bordered mb-0">
                        <tbody>
                            <tr>
                                <th style="width: 200px;">Path / Name</th>
                                <td><strong>${model.name()}</strong></td>
                            </tr>
                            <tr>
                                <th>Checksum (Digest)</th>
                                <td><code>${model.checksum()}</code></td>
                            </tr>
                            <tr>
                                <th>MIME Type</th>
                                <td>${model.mimetype() != null && !model.mimetype().isEmpty() ? model.mimetype() : "-"}</td>
                            </tr>
                            <tr>
                                <th>PRONOM Format</th>
                                <td>${model.pronom() != null && !model.pronom().isEmpty() ? model.pronom() : "-"}</td>
                            </tr>
                            <tr>
                                <th>File Size</th>
                                <td>${model.sizeStr()} (${model.size()} bytes)</td>
                            </tr>
                            <tr>
                                <th>Extension</th>
                                <td>${model.extension() != null && !model.extension().isEmpty() ? model.extension() : "-"}</td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- Thumbnails if present -->
            @if(model.thumbnails() != null && !model.thumbnails().isEmpty())
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">Thumbnails</h5>
                </div>
                <div class="card-body">
                    <div class="row g-3">
                    @for(ThumbnailInfoModel thumb : model.thumbnails())
                        <div class="col-6 col-md-3 text-center">
                            <div class="border rounded p-2 bg-light">
                                <img src="${DisplayUtils.getRelativePathToObject(model.name())}raw/${DisplayUtils.pathEscape(thumb.thumbDigest())}/${DisplayUtils.pathEscape(thumb.path())}" class="img-fluid rounded mb-2" style="max-height: 150px;" alt="Thumbnail">
                                <div class="small text-muted text-truncate">${thumb.path()}</div>
                            </div>
                        </div>
                    @endfor
                    </div>
                </div>
            </div>
            @endif

            <!-- Migrations if present -->
            @if(model.migrations() != null && !model.migrations().isEmpty())
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">Migrations / Derivative Formats</h5>
                </div>
                <div class="card-body">
                    <table class="table table-sm table-striped">
                        <thead>
                            <tr>
                                <th>Derivative Path</th>
                                <th>MIME Type</th>
                                <th>Digest</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        @for(MigrationInfoModel mig : model.migrations())
                            <tr>
                                <td>${mig.path()}</td>
                                <td>${mig.mimeType()}</td>
                                <td><code>${mig.targetDigest()}</code></td>
                                <td>
                                    <a href="${DisplayUtils.getRelativePathToObject(model.name())}raw/${DisplayUtils.pathEscape(mig.targetDigest())}/${DisplayUtils.pathEscape(mig.path())}" target="_blank" class="btn btn-sm btn-outline-secondary py-0">View</a>
                                </td>
                            </tr>
                        @endfor
                        </tbody>
                    </table>
                </div>
            </div>
            @endif

            <!-- Technical Metadata / Indexer Data -->
            @if(model.indexer() != null && !model.indexer().isEmpty())
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">Indexer & Technical Metadata</h5>
                </div>
                <div class="card-body">
                    <pre class="bg-light p-3 rounded mb-0" style="max-height: 400px; overflow: auto;"><code>${DisplayUtils.toJson(model.indexer())}</code></pre>
                </div>
            </div>
            @endif

            @if(model.technical() != null && !model.technical().isEmpty())
            <div class="card mb-4">
                <div class="card-header bg-white">
                    <h5 class="card-title mb-0">Extension Properties</h5>
                </div>
                <div class="card-body">
                    <pre class="bg-light p-3 rounded mb-0" style="max-height: 400px; overflow: auto;"><code>${DisplayUtils.toJson(model.technical())}</code></pre>
                </div>
            </div>
            @endif

        </div>
    </div>
</div>
</body>
</html>
