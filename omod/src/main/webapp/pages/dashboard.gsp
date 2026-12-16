<%
    ui.decorateWith("appui", "standardEmrPage")
    ui.includeCss("reconciliationapp", "reconciliation.css")
    ui.includeJavascript("reconciliationapp", "chartjs/chart.umd.min.js")
    def chartUrl = ui.actionLink("reconciliationapp", "dashboardChart", "totals")
    def loadingMessage = ui.message("reconciliationapp.dashboard.loading")
    def errorMessage = ui.message("reconciliationapp.dashboard.chartError")
    def billLabel = ui.message("reconciliationapp.dashboard.bill100")
    def insuranceLabel = ui.message("reconciliationapp.dashboard.insurance100")
    def monthNames = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
    def monthNamesJs = monthNames.collect { "'" + it + "'" }.join(', ')
%>
<script>
    var breadcrumbs = [
        { icon: "icon-home", link: '/' + OPENMRS_CONTEXT_PATH + '/index.htm' },
        { label: "${ui.message('reconciliationapp.dashboard.label')}" }
    ];
    jq(function () {
        var chart = null;
        var status = jq('#recon-chart-status');
        var monthNames = [${monthNamesJs}];
        var year = ${chartYear};
        var month = parseInt('${chartMonth}', 10);
        var minYear = ${chartYears ? chartYears.last() : chartYear};
        var maxYear = ${chartYears ? chartYears.first() : chartYear};
        function selectedMonth() {
            var value = month < 10 ? '0' + month : String(month);
            return year + '-' + value;
        }
        function paint() {
            jq('#recon-month-label').text(monthNames[month - 1] + ' ' + year);
            jq('#recon-year-label').text(year);
            jq('#recon-month-grid button').each(function () {
                jq(this).toggleClass('selected', parseInt(jq(this).attr('data-month'), 10) === month);
            });
            jq('#recon-year-prev').prop('disabled', year <= minYear);
            jq('#recon-year-next').prop('disabled', year >= maxYear);
        }
        function show(data) {
            var labels = (data && data.labels) ? data.labels : [];
            var bill = (data && data.billTotals) ? data.billTotals : [];
            var insurance = (data && data.insuranceTotals) ? data.insuranceTotals : [];
            if (chart) {
                chart.destroy();
                chart = null;
            }
            chart = new Chart(document.getElementById('recon-dashboard-chart'), {
                type: 'bar',
                data: {
                    labels: labels,
                    datasets: [
                        { label: "${billLabel}", data: bill, backgroundColor: '#1f7a4d' },
                        { label: "${insuranceLabel}", data: insurance, backgroundColor: '#2f6f9f' }
                    ]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    scales: {
                        x: { ticks: { maxRotation: 60, minRotation: 0 } },
                        y: { beginAtZero: true }
                    }
                }
            });
        }
        function load() {
            status.text("${loadingMessage}");
            jq.ajax({
                url: "${chartUrl}",
                dataType: 'json',
                cache: false,
                data: { month: selectedMonth() }
            }).done(function (data) {
                status.text('');
                show(data);
            }).fail(function () {
                status.text("${errorMessage}");
            });
        }
        jq('#recon-month-button').on('click', function (event) {
            event.stopPropagation();
            jq('#recon-month-popup').toggle();
        });
        jq('#recon-year-prev').on('click', function (event) {
            event.stopPropagation();
            if (year > minYear) {
                year -= 1;
                paint();
            }
        });
        jq('#recon-year-next').on('click', function (event) {
            event.stopPropagation();
            if (year < maxYear) {
                year += 1;
                paint();
            }
        });
        jq('#recon-month-grid').on('click', 'button', function (event) {
            event.stopPropagation();
            month = parseInt(jq(this).attr('data-month'), 10);
            paint();
            jq('#recon-month-popup').hide();
            load();
        });
        jq(document).on('click', function () {
            jq('#recon-month-popup').hide();
        });
        jq('#recon-month-popup').on('click', function (event) {
            event.stopPropagation();
        });
        paint();
        load();
    });
</script>

<div class="recon-page">
    ${ui.includeFragment("reconciliationapp", "reconciliation/reconNav", [activeTab: "dashboard"])}
    <div class="recon-chart-panel">
        <div class="recon-month-picker">
            <span>${ui.message("reconciliationapp.dashboard.month")}</span>
            <button type="button" id="recon-month-button" class="recon-month-button">
                <span id="recon-month-label"></span>
                <i class="icon-calendar"></i>
            </button>
            <div id="recon-month-popup" class="recon-month-popup" style="display:none;">
                <div class="recon-month-popup-year">
                    <button type="button" id="recon-year-prev" aria-label="Previous year">&lsaquo;</button>
                    <span id="recon-year-label"></span>
                    <button type="button" id="recon-year-next" aria-label="Next year">&rsaquo;</button>
                </div>
                <div id="recon-month-grid" class="recon-month-grid">
                    <% monthNames.eachWithIndex { name, index -> %>
                    <button type="button" data-month="${index + 1}">${name.substring(0, 3)}</button>
                    <% } %>
                </div>
            </div>
        </div>
        <p id="recon-chart-status" class="recon-chart-status"></p>
        <div class="recon-chart-wrap">
            <canvas id="recon-dashboard-chart"></canvas>
        </div>
    </div>
    <% if (showIremboChart) { %>
    <%
        def iremboUrl = ui.actionLink("reconciliationapp", "iremboChart", "minutes")
        def iremboSaveUrl = ui.actionLink("reconciliationapp", "iremboChart", "saveRefresh")
        def iremboLoading = ui.message("reconciliationapp.dashboard.loading")
        def iremboError = ui.message("reconciliationapp.dashboard.chartError")
        def iremboRequests = ui.message("reconciliationapp.dashboard.iremboRequests")
        def iremboAverage = ui.message("reconciliationapp.dashboard.iremboAverage")
        def iremboSaved = ui.message("reconciliationapp.dashboard.iremboSaved")
    %>
    <script>
        jq(function () {
            var iremboChart = null;
            var iremboTimer = null;
            var iremboStatus = jq('#recon-irembo-chart-status');
            function pulse() {
                var dot = jq('#recon-irembo-live');
                dot.removeClass('pulse');
                window.setTimeout(function () { dot.addClass('pulse'); }, 20);
            }
            function schedule(seconds) {
                if (iremboTimer) {
                    window.clearTimeout(iremboTimer);
                }
                var wait = (seconds && seconds >= 10 ? seconds : 30) * 1000;
                iremboTimer = window.setTimeout(loadIrembo, wait);
            }
            function showIrembo(data) {
                var averages = (data && data.avgDurationMs) ? data.avgDurationMs : [];
                var averagePoints = [];
                for (var i = 0; i < averages.length; i++) {
                    averagePoints.push(averages[i] == null ? 0 : averages[i]);
                }
                if (iremboChart) {
                    iremboChart.destroy();
                    iremboChart = null;
                }
                iremboChart = new Chart(document.getElementById('recon-irembo-chart'), {
                    type: 'line',
                    data: {
                        labels: (data && data.labels) ? data.labels : [],
                        datasets: [
                            {
                                label: "${iremboRequests}",
                                data: (data && data.counts) ? data.counts : [],
                                borderColor: '#1f7a4d',
                                backgroundColor: 'rgba(31, 122, 77, 0.15)',
                                yAxisID: 'y',
                                tension: 0.2
                            },
                            {
                                label: "${iremboAverage}",
                                data: averagePoints,
                                borderColor: '#2f6f9f',
                                backgroundColor: 'rgba(47, 111, 159, 0.12)',
                                yAxisID: 'y1',
                                spanGaps: true,
                                tension: 0.2
                            }
                        ]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        scales: {
                            x: { ticks: { maxRotation: 0, autoSkip: true, maxTicksLimit: 7 } },
                            y: { beginAtZero: true, position: 'left', title: { display: true, text: "${iremboRequests}" } },
                            y1: {
                                beginAtZero: true,
                                position: 'right',
                                grid: { drawOnChartArea: false },
                                title: { display: true, text: "${iremboAverage}" }
                            }
                        }
                    }
                });
            }
            function loadIrembo() {
                iremboStatus.text("${iremboLoading}");
                jq.ajax({
                    url: "${iremboUrl}",
                    dataType: 'json',
                    cache: false
                }).done(function (data) {
                    iremboStatus.text('');
                    var seconds = data && data.refreshSeconds ? data.refreshSeconds : 30;
                    jq('#recon-irembo-refresh-seconds').val(seconds);
                    showIrembo(data);
                    pulse();
                    schedule(seconds);
                }).fail(function () {
                    iremboStatus.text("${iremboError}");
                    schedule(30);
                });
            }
            jq('#recon-irembo-refresh-save').on('click', function () {
                jq.ajax({
                    url: "${iremboSaveUrl}",
                    method: 'POST',
                    dataType: 'json',
                    data: { seconds: jq('#recon-irembo-refresh-seconds').val() }
                }).done(function (data) {
                    var seconds = data && data.refreshSeconds ? data.refreshSeconds : 30;
                    jq('#recon-irembo-refresh-seconds').val(seconds);
                    iremboStatus.text("${iremboSaved}");
                    schedule(seconds);
                }).fail(function () {
                    iremboStatus.text("${iremboError}");
                });
            });
            loadIrembo();
        });
    </script>
    <div class="recon-chart-panel">
        <div class="recon-irembo-chart-head">
            <h3><span id="recon-irembo-live" class="recon-live-dot"></span> ${ui.message("reconciliationapp.dashboard.iremboTitle")}</h3>
            <label class="recon-irembo-refresh">
                ${ui.message("reconciliationapp.dashboard.iremboRefresh")}
                <input id="recon-irembo-refresh-seconds" type="number" min="10" max="120" value="30"/>
                <button type="button" id="recon-irembo-refresh-save">${ui.message("reconciliationapp.dashboard.iremboSave")}</button>
            </label>
        </div>
        <p id="recon-irembo-chart-status" class="recon-chart-status"></p>
        <div class="recon-chart-wrap">
            <canvas id="recon-irembo-chart"></canvas>
        </div>
    </div>
    <% } %>
</div>
