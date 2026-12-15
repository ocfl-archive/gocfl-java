@import org.objectspace.gocfl.cli.display.model.ReportModel
@import org.objectspace.gocfl.cli.display.model.VersionInfoModel
@import org.objectspace.gocfl.cli.display.model.FileInfoModel
@import org.objectspace.gocfl.cli.display.model.AreaStatModel
@import org.objectspace.gocfl.cli.display.DisplayUtils
@param ReportModel model
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <title>OCFL Archive Report - ${model.id()}</title>
    @if(model.polyfilled())
    <script src="../../../static/js/paged.polyfill.js"></script>
    @endif
    <link href="../../../static/css/interface.css" rel="stylesheet" type="text/css" />
    <link rel="icon" type="image/x-icon" href="../../../static/favicon.ico">
    <style>
        :root {
            --primary: #1e3a8a;
            --text-main: #1f2937;
            --border-color: #e5e7eb;
            --bg-subtle: #f9fafb;
        }

        body {
            font-family: system-ui, -apple-system, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
            color: var(--text-main);
            line-height: 1.45;
            font-size: 9.5pt;
            margin: 0;
            padding: 20px;
            background: #ffffff;
        }

        @page {
            size: A4;
            margin: 20mm 18mm 20mm 18mm;
        }

        .report-header {
            border-bottom: 2px solid var(--primary);
            padding-bottom: 12px;
            margin-bottom: 24px;
        }

        .report-title {
            font-size: 18pt;
            font-weight: 700;
            color: var(--primary);
            margin: 0 0 6px 0;
        }

        .report-subtitle {
            font-size: 11pt;
            color: #4b5563;
            margin: 0;
        }

        .section-title {
            font-size: 13pt;
            font-weight: 600;
            color: #111827;
            margin-top: 24px;
            margin-bottom: 12px;
            border-bottom: 1px solid var(--border-color);
            padding-bottom: 4px;
        }

        .stat-grid {
            display: grid;
            grid-template-columns: repeat(4, 1fr);
            gap: 12px;
            margin-bottom: 20px;
        }

        .stat-box {
            border: 1px solid var(--border-color);
            border-radius: 6px;
            padding: 10px;
            background-color: var(--bg-subtle);
        }

        .stat-label {
            font-size: 8pt;
            color: #6b7280;
            text-transform: uppercase;
            margin-bottom: 4px;
        }

        .stat-value {
            font-size: 14pt;
            font-weight: 700;
            color: var(--primary);
        }

        table.report-table {
            width: 100%;
            border-collapse: collapse;
            font-size: 8.5pt;
            margin-bottom: 20px;
        }

        table.report-table th, table.report-table td {
            border: 1px solid var(--border-color);
            padding: 6px 8px;
            text-align: left;
        }

        table.report-table th {
            background-color: var(--bg-subtle);
            font-weight: 600;
        }

        .badge-pronom {
            background: #e0f2fe;
            color: #0369a1;
            padding: 2px 6px;
            border-radius: 4px;
            font-size: 7.5pt;
        }

        @media print {
            body { padding: 0; }
            .no-print { display: none !important; }
        }
    </style>
</head>
<body>
    <div class="no-print text-end mb-3">
        <button onclick="window.print()" class="btn btn-primary btn-sm me-2">Print / Save as PDF</button>
        <a href="../${DisplayUtils.pathEscape(model.id())}" class="btn btn-outline-secondary btn-sm">Back to Object</a>
    </div>

    <!-- Header -->
    <div class="report-header">
        <h1 class="report-title">OCFL Archive Report</h1>
        <p class="report-subtitle"><strong>Object ID:</strong> ${model.id()}</p>
        <p class="text-muted small mb-0 mt-1">Generated: ${model.created()} | Tool: ${model.gocfl()} | Storage Root: ${model.storageroot()}</p>
    </div>

    <!-- Summary Stats -->
    <div class="stat-grid">
        <div class="stat-box">
            <div class="stat-label">Head Files</div>
            <div class="stat-value">${model.numFiles()}</div>
        </div>
        <div class="stat-box">
            <div class="stat-label">Unique Stored Files</div>
            <div class="stat-value">${model.differentFiles()}</div>
        </div>
        <div class="stat-box">
            <div class="stat-label">Total Size</div>
            <div class="stat-value">${model.sizeStr()}</div>
        </div>
        <div class="stat-box">
            <div class="stat-label">Versions</div>
            <div class="stat-value">${model.versions().size()}</div>
        </div>
    </div>

    <!-- Versions Section -->
    <h2 class="section-title">Object Versions</h2>
    <table class="report-table">
        <thead>
            <tr>
                <th style="width: 80px;">Version</th>
                <th style="width: 150px;">Created</th>
                <th>Message</th>
                <th style="width: 180px;">Committer</th>
                <th style="width: 70px; text-align: right;">Files</th>
                <th style="width: 90px; text-align: right;">Size</th>
            </tr>
        </thead>
        <tbody>
        @for(var entry : model.versions().entrySet())
            <tr>
                <td><strong>${entry.getKey()}</strong></td>
                <td>${entry.getValue().created()}</td>
                <td>${entry.getValue().message()}</td>
                <td>${entry.getValue().formattedUser()}</td>
                <td style="text-align: right;">${entry.getValue().numFiles()}</td>
                <td style="text-align: right;">${entry.getValue().sizeStr()}</td>
            </tr>
        @endfor
        </tbody>
    </table>

    <!-- Format Distribution -->
    @if((model.mimeTypes() != null && !model.mimeTypes().isEmpty()) || (model.pronoms() != null && !model.pronoms().isEmpty()))
    <h2 class="section-title">Format Distribution</h2>
    <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 16px;">
        @if(model.mimeTypes() != null && !model.mimeTypes().isEmpty())
        <div>
            <h4>MIME Types</h4>
            <table class="report-table">
                <thead>
                    <tr>
                        <th>MIME Type</th>
                        <th style="width: 70px; text-align: right;">Count</th>
                    </tr>
                </thead>
                <tbody>
                @for(var entry : model.mimeTypes().entrySet())
                    <tr>
                        <td><code>${entry.getKey()}</code></td>
                        <td style="text-align: right;">${entry.getValue()}</td>
                    </tr>
                @endfor
                </tbody>
            </table>
        </div>
        @endif

        @if(model.pronoms() != null && !model.pronoms().isEmpty())
        <div>
            <h4>PRONOM Formats</h4>
            <table class="report-table">
                <thead>
                    <tr>
                        <th>PRONOM</th>
                        <th style="width: 70px; text-align: right;">Count</th>
                    </tr>
                </thead>
                <tbody>
                @for(var entry : model.pronoms().entrySet())
                    <tr>
                        <td><span class="badge-pronom">${entry.getKey()}</span></td>
                        <td style="text-align: right;">${entry.getValue()}</td>
                    </tr>
                @endfor
                </tbody>
            </table>
        </div>
        @endif
    </div>
    @endif

    <!-- Manifest Files -->
    <h2 class="section-title">Object Manifest (${model.manifest().size()} files)</h2>
    <table class="report-table">
        <thead>
            <tr>
                <th>Path in Storage</th>
                <th>MIME Type</th>
                <th>PRONOM</th>
                <th style="width: 80px; text-align: right;">Size</th>
                <th>Checksum</th>
            </tr>
        </thead>
        <tbody>
        @for(FileInfoModel file : model.manifest())
            <tr>
                <td><strong>${file.name()}</strong></td>
                <td>${file.mimetype() != null ? file.mimetype() : "-"}</td>
                <td>${file.pronom() != null ? file.pronom() : "-"}</td>
                <td style="text-align: right;">${file.sizeStr()}</td>
                <td><code style="font-size: 7.5pt;">${file.checksum()}</code></td>
            </tr>
        @endfor
        </tbody>
    </table>
</body>
</html>
