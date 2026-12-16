<%
    ui.decorateWith("appui", "standardEmrPage")
    ui.includeCss("reconciliationapp", "reconciliation.css")
    ui.includeCss("reconciliationapp", "select2.min.css")
    ui.includeJavascript("reconciliationapp", "select2/select2.min.js")

    def pageLinks = { targetPage ->
        def params = [
                month          : reportMonth,
                insuranceFilter: insuranceFilter,
                page           : targetPage
        ]
        return ui.pageLink("reconciliationapp", "insuranceReport", params)
    }
    def pagerShowing = ui.message("reconciliationapp.pager.showing")
            .replace("{0}", String.valueOf(fromIndex))
            .replace("{1}", String.valueOf(toIndex))
            .replace("{2}", String.valueOf(totalCount))
    def pagerPageLabel = ui.message("reconciliationapp.pager.page")
            .replace("{0}", String.valueOf(page))
            .replace("{1}", String.valueOf(totalPages))
%>
<script>
    var breadcrumbs = [
        { icon: "icon-home", link: '/' + OPENMRS_CONTEXT_PATH + '/index.htm' },
        { label: "${ui.message('reconciliationapp.dashboard.label')}", link: "${ui.pageLink('reconciliationapp', 'dashboard')}" },
        { label: "${ui.message('reconciliationapp.insuranceReport.title')}" }
    ];
    jq(function () {
        jq('#insurance-report-filter').select2({
            allowClear: true,
            width: '100%',
            placeholder: "${ui.message('reconciliationapp.filter.insuranceAll')}"
        });
    });
</script>
<div class="recon-page">
    ${ui.includeFragment("reconciliationapp", "reconciliation/reconNav", [activeTab: "insuranceReport"])}
    <h2>${ui.message("reconciliationapp.insuranceReport.title")}</h2>
    <% if (noAssignedInsurances) { %>
    <p class="recon-scope-note">${ui.message("reconciliationapp.scope.noAssignments")}</p>
    <% } %>
    <form id="insurance-filter-form" class="recon-filters" method="get">
        ${ ui.includeFragment("reconciliationapp", "reconciliation/monthPicker", [
                pickerId: "insurance-month",
                formId: "insurance-filter-form",
                monthValue: reportMonth,
                selectedYear: reportYear,
                selectedMonth: reportMonthNumber,
                years: reportYears
        ]) }
        <label class="recon-insurance-filter">${ui.message("reconciliationapp.filter.insurance")}
            <select id="insurance-report-filter" name="insuranceFilter">
                <option value="">${ui.message("reconciliationapp.filter.insuranceAll")}</option>
                <% (insuranceOptions ?: []).each { option ->
                    def selected = insuranceFilter && (insuranceFilter == option.value || 'id:' + insuranceFilter == option.value)
                %>
                <option value="${ui.encodeHtmlAttribute(option.value)}" ${selected ? 'selected="selected"' : ''}>
                    ${ui.encodeHtmlContent(option.label)}</option>
                <% } %>
            </select>
        </label>
        <button class="confirm" type="submit">${ui.message("reconciliationapp.filter.apply")}</button>
        <% if (canRefreshEtl) { %>
        <button class="recon-voucher-open" type="button">${ui.message("reconciliationapp.voucherSearch.open")}</button>
        <% } %>
    </form>
    <% if (canRefreshEtl) { %>
    ${ ui.includeFragment("reconciliationapp", "reconciliation/voucherSearch", [
            pageName: "insuranceReport",
            monthValue: reportMonth,
            insuranceFilter: insuranceFilter,
            voucher: voucher,
            voucherFound: voucherFound,
            voucherMessage: voucherMessage
    ]) }
    <form method="post" id="insurance-refresh-form">
        <% if (voucherFound) { %>
        <input type="hidden" name="voucher" value="${ui.encodeHtmlAttribute(voucher)}"/>
        <% } %>
        <input type="hidden" name="month" value="${ui.encodeHtmlAttribute(reportMonth)}"/>
        <input type="hidden" name="insuranceFilter" value="${ui.encodeHtmlAttribute(insuranceFilter)}"/>
        <input type="hidden" name="page" value="${page}"/>
    </form>
    <% } %>
    <div class="recon-table-wrap">
    <table class="recon-table">
        <thead><tr>
            <th>${ui.message("reconciliationapp.field.globalBill")}</th>
            <th>${ui.message("reconciliationapp.field.patient")}</th>
            <th>${ui.message("reconciliationapp.field.cardNumber")}</th>
            <th>${ui.message("reconciliationapp.field.insurance")}</th>
            <th>${ui.message("reconciliationapp.field.admissionDate")}</th>
            <th>${ui.message("reconciliationapp.field.dischargeDate")}</th>
            <th>${ui.message("reconciliationapp.field.total")}</th>
            <th>${ui.message("reconciliationapp.field.insuranceShare")}</th>
            <th>${ui.message("reconciliationapp.field.patientShare")}</th>
            <% if (canRefreshEtl) { %>
            <th></th>
            <% } %>
        </tr></thead>
        <tbody>
        <% (rows ?: []).each { row ->
            def mismatchSummary = mismatches ? mismatches[row.globalBillId] : null
            def refreshTooltip = ''
            if (mismatchSummary && canRefreshEtl) {
                def reasonLines = mismatchSummary.mismatchReasons.collect { reason -> '- ' + ui.message(reason.code, reason.args) }
                refreshTooltip = ([ui.message('reconciliationapp.billReport.refreshEtl'), '',
                                   ui.message('reconciliationapp.mismatch.title') + ':'] + reasonLines).join('\n')
            }
        %>
        <tr class="${mismatchSummary ? 'recon-mismatch' : ''}">
            <td>
                <% def voucherLabel = ui.encodeHtmlContent(row.globalBillIdentifier ?: row.globalBillId.toString())
                   def detailsOpen = !checkerWaitsForLock || (lockedGlobalBillIds && lockedGlobalBillIds.contains(row.globalBillId))
                %>
                <% if (detailsOpen) { %>
                <a href="${ui.pageLink('reconciliationapp', 'globalBill', [globalBillId: row.globalBillId])}">${voucherLabel}</a>
                <% } else { %>
                <span class="recon-voucher-pending" title="${ui.message('reconciliationapp.globalBill.lockedRequired')}">${voucherLabel}</span>
                <% } %>
            </td>
            <td>${ui.encodeHtmlContent(row.beneficiaryName ?: row.patientIdentifier ?: '')}</td>
            <td>${ui.encodeHtmlContent(row.cardNumber ?: '')}</td>
            <td>${ui.encodeHtmlContent(row.insuranceName ?: '')}</td>
            <td>${row.admissionDate ? ui.formatDatePretty(row.admissionDate) : ''}</td>
            <td>${row.closingDate ? ui.formatDatePretty(row.closingDate) : ''}</td>
            <td>${row.total100 ?: 0}</td>
            <td>${row.totalInsurance ?: 0}</td>
            <td>${row.totalPatient ?: 0}</td>
            <% if (canRefreshEtl) { %>
            <td class="recon-actions-cell">
                <% if (mismatchSummary) { %>
                <button class="confirm recon-row-refresh" type="submit" form="insurance-refresh-form"
                        name="refreshGlobalBillId" value="${row.globalBillId}"
                        title="${ui.encodeHtmlAttribute(refreshTooltip)}"
                        aria-label="${ui.encodeHtmlAttribute(refreshTooltip)}">
                    <i class="icon-refresh"></i>
                </button>
                <% } %>
            </td>
            <% } %>
        </tr>
        <% } %>
        <% if (!rows) { %>
        <tr><td colspan="${canRefreshEtl ? 10 : 9}">${ui.message("reconciliationapp.empty")}</td></tr>
        <% } %>
        </tbody>
    </table>
    </div>

    <div class="recon-pager">
        <span>${ui.encodeHtmlContent(pagerShowing)}</span>
        <span class="recon-pager-links">
            <% if (page > 1) { %>
            <a href="${pageLinks(page - 1)}">${ui.message("reconciliationapp.pager.previous")}</a>
            <% } else { %>
            <span class="disabled">${ui.message("reconciliationapp.pager.previous")}</span>
            <% } %>
            <span>${ui.encodeHtmlContent(pagerPageLabel)}</span>
            <% if (page < totalPages) { %>
            <a href="${pageLinks(page + 1)}">${ui.message("reconciliationapp.pager.next")}</a>
            <% } else { %>
            <span class="disabled">${ui.message("reconciliationapp.pager.next")}</span>
            <% } %>
        </span>
    </div>
</div>
