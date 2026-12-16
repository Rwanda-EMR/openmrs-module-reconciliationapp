<%
    ui.decorateWith("appui", "standardEmrPage")
    ui.includeCss("reconciliationapp", "reconciliation.css")
    def listUrl = ui.actionLink("reconciliationapp", "iremboHttpLog", "list")
    def detailUrl = ui.actionLink("reconciliationapp", "iremboHttpLog", "detail")
    def emptyMessage = ui.message("reconciliationapp.empty")
    def errorMessage = ui.message("reconciliationapp.dashboard.chartError")
    def filterStopped = ui.message("reconciliationapp.irembo.filterStopped")
    def detailLabel = ui.message("reconciliationapp.irembo.detail")
    def closeLabel = ui.message("reconciliationapp.irembo.close")
    def requestLabel = ui.message("reconciliationapp.irembo.requestBody")
    def responseLabel = ui.message("reconciliationapp.irembo.responseBody")
    def errorLabel = ui.message("reconciliationapp.irembo.error")
    def timeLabel = ui.message("reconciliationapp.irembo.time")
    def methodLabel = ui.message("reconciliationapp.irembo.method")
    def urlLabel = ui.message("reconciliationapp.irembo.url")
    def statusLabel = ui.message("reconciliationapp.irembo.status")
    def durationLabel = ui.message("reconciliationapp.irembo.duration")
%>
<script>
    var breadcrumbs = [
        { icon: "icon-home", link: '/' + OPENMRS_CONTEXT_PATH + '/index.htm' },
        { label: "${ui.message('reconciliationapp.dashboard.label')}", link: "${ui.pageLink('reconciliationapp', 'dashboard')}" },
        { label: "${ui.message('reconciliationapp.irembo.title')}" }
    ];
    jq(function () {
        var live = true;
        var applying = false;
        var timer = null;
        var status = jq('#recon-irembo-status');
        function text(value) {
            return value == null ? '' : String(value);
        }
        function statusText(row) {
            if (row.status != null && row.status !== '') {
                return String(row.status);
            }
            return text(row.errorMessage);
        }
        function isSuccessStatus(row) {
            var code = parseInt(row.status, 10);
            return !isNaN(code) && code >= 200 && code <= 299;
        }
        function render(rows) {
            var body = jq('#recon-irembo-rows');
            body.empty();
            if (!rows || !rows.length) {
                body.append('<tr><td colspan="6">${emptyMessage}</td></tr>');
                return;
            }
            jq.each(rows, function (_, row) {
                var tr = jq('<tr></tr>');
                if (!isSuccessStatus(row)) {
                    tr.addClass('recon-http-error');
                }
                tr.append(jq('<td></td>').text(text(row.startedAt)));
                tr.append(jq('<td></td>').text(text(row.method)));
                tr.append(jq('<td class="recon-log-url"></td>').text(text(row.url)));
                tr.append(jq('<td></td>').text(statusText(row)));
                tr.append(jq('<td></td>').text(text(row.durationMs)));
                var button = jq('<button type="button" class="recon-log-detail"></button>').text('${detailLabel}');
                button.attr('data-id', row.id);
                tr.append(jq('<td></td>').append(button));
                body.append(tr);
            });
        }
        function schedule() {
            if (timer) {
                clearInterval(timer);
                timer = null;
            }
            if (live) {
                timer = setInterval(load, 15000);
            }
        }
        function load() {
            var data = {};
            if (!live) {
                data.from = jq('#irembo-from-field').val();
                data.to = jq('#irembo-to-field').val();
            }
            jq.ajax({
                url: "${listUrl}",
                dataType: 'json',
                cache: false,
                data: data
            }).done(function (payload) {
                if (payload && payload.error) {
                    status.text(payload.error);
                    render([]);
                    return;
                }
                status.text(live ? '' : "${filterStopped}");
                if (live && payload) {
                    applying = true;
                    jq('#irembo-from-field').val(payload.from || '');
                    jq('#irembo-to-field').val(payload.to || '');
                    jq('#irembo-from-display').val(payload.fromDisplay || '');
                    jq('#irembo-to-display').val(payload.toDisplay || '');
                    applying = false;
                }
                render(payload ? payload.rows : []);
            }).fail(function () {
                status.text("${errorMessage}");
            });
        }
        jq('#irembo-from-wrapper, #irembo-to-wrapper').on('changeDate', function () {
            if (applying) {
                return;
            }
            live = false;
            schedule();
            load();
        });
        jq('#recon-irembo-rows').on('click', '.recon-log-detail', function () {
            var id = jq(this).attr('data-id');
            jq.ajax({
                url: "${detailUrl}",
                dataType: 'json',
                cache: false,
                data: { id: id }
            }).done(function (row) {
                if (!row || !row.found) {
                    return;
                }
                jq('#recon-irembo-detail-time').text(text(row.startedAt));
                jq('#recon-irembo-detail-method').text(text(row.method));
                jq('#recon-irembo-detail-url').text(text(row.url));
                jq('#recon-irembo-detail-status').text(statusText(row));
                jq('#recon-irembo-detail-duration').text(text(row.durationMs));
                jq('#recon-irembo-detail-error').text(text(row.errorMessage));
                jq('#recon-irembo-detail-request').text(text(row.requestBody));
                jq('#recon-irembo-detail-response').text(text(row.responseBody));
                jq('#recon-irembo-modal').addClass('open');
            });
        });
        jq('#recon-irembo-close, #recon-irembo-modal').on('click', function (event) {
            if (event.target === this) {
                jq('#recon-irembo-modal').removeClass('open');
            }
        });
        load();
        schedule();
    });
</script>

<div class="recon-page">
    ${ui.includeFragment("reconciliationapp", "reconciliation/reconNav", [activeTab: "iremboHttp"])}
    <h2>${ui.message("reconciliationapp.irembo.title")}</h2>
    <p>${ui.message("reconciliationapp.irembo.description")}</p>
    <div class="recon-filters recon-irembo-filters">
        ${ ui.includeFragment("uicommons", "field/datetimepicker", [
                id: "irembo-from",
                label: "reconciliationapp.irembo.from",
                formFieldName: "from",
                useTime: true,
                defaultDate: fromDate
        ]) }
        ${ ui.includeFragment("uicommons", "field/datetimepicker", [
                id: "irembo-to",
                label: "reconciliationapp.irembo.to",
                formFieldName: "to",
                useTime: true,
                defaultDate: toDate
        ]) }
    </div>
    <p id="recon-irembo-status" class="recon-chart-status"></p>
    <div class="recon-table-wrap">
        <table class="recon-table">
            <thead>
            <tr>
                <th>${timeLabel}</th>
                <th>${methodLabel}</th>
                <th>${urlLabel}</th>
                <th>${statusLabel}</th>
                <th>${durationLabel}</th>
                <th></th>
            </tr>
            </thead>
            <tbody id="recon-irembo-rows"></tbody>
        </table>
    </div>
</div>

<div id="recon-irembo-modal" class="recon-modal-backdrop">
    <div class="recon-modal recon-log-modal">
        <h3>${ui.message("reconciliationapp.irembo.detail")}</h3>
        <dl class="recon-verified-details">
            <div><dt>${timeLabel}</dt><dd id="recon-irembo-detail-time"></dd></div>
            <div><dt>${methodLabel}</dt><dd id="recon-irembo-detail-method"></dd></div>
            <div><dt>${urlLabel}</dt><dd id="recon-irembo-detail-url"></dd></div>
            <div><dt>${statusLabel}</dt><dd id="recon-irembo-detail-status"></dd></div>
            <div><dt>${durationLabel}</dt><dd id="recon-irembo-detail-duration"></dd></div>
            <div><dt>${errorLabel}</dt><dd id="recon-irembo-detail-error"></dd></div>
        </dl>
        <h4>${requestLabel}</h4>
        <pre id="recon-irembo-detail-request" class="recon-log-body"></pre>
        <h4>${responseLabel}</h4>
        <pre id="recon-irembo-detail-response" class="recon-log-body"></pre>
        <div class="recon-modal-actions">
            <button type="button" id="recon-irembo-close">${closeLabel}</button>
        </div>
    </div>
</div>
