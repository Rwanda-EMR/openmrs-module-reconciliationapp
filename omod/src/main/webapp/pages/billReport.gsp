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
        return ui.pageLink("reconciliationapp", "billReport", params)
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
        { label: "${ui.message('reconciliationapp.billReport.title')}" }
    ];
    jq(function () {
        jq('#bill-insurance-filter').select2({
            allowClear: true,
            width: '100%',
            placeholder: "${ui.message('reconciliationapp.filter.insuranceAll')}"
        });
        jq('#bill-lock-form').on('submit', function () {
            var submitted = document.activeElement;
            jq(this).find('button[type=submit]').each(function () {
                if (this !== submitted) {
                    jq(this).prop('disabled', true);
                }
            });
        });
    });
</script>
<div class="recon-page">
    ${ui.includeFragment("reconciliationapp", "reconciliation/reconNav", [activeTab: "billReport"])}
    <h2>${ui.message("reconciliationapp.billReport.title")}</h2>
    <% if (noAssignedInsurances) { %>
    <p class="recon-scope-note">${ui.message("reconciliationapp.scope.noAssignments")}</p>
    <% } %>
    <form id="bill-filter-form" class="recon-filters" method="get">
        ${ ui.includeFragment("reconciliationapp", "reconciliation/monthPicker", [
                pickerId: "bill-month",
                formId: "bill-filter-form",
                monthValue: reportMonth,
                selectedYear: reportYear,
                selectedMonth: reportMonthNumber,
                years: reportYears
        ]) }
        <label class="recon-insurance-filter">${ui.message("reconciliationapp.filter.insurance")}
            <select id="bill-insurance-filter" name="insuranceFilter" data-allow-clear="true">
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
            pageName: "billReport",
            monthValue: reportMonth,
            insuranceFilter: insuranceFilter,
            voucher: voucher,
            voucherFound: voucherFound,
            voucherMessage: voucherMessage
    ]) }
    <form method="post" id="bill-refresh-form">
        <% if (voucherFound) { %>
        <input type="hidden" name="voucher" value="${ui.encodeHtmlAttribute(voucher)}"/>
        <% } %>
        <input type="hidden" name="month" value="${ui.encodeHtmlAttribute(reportMonth)}"/>
        <input type="hidden" name="insuranceFilter" value="${ui.encodeHtmlAttribute(insuranceFilter)}"/>
        <input type="hidden" name="page" value="${page}"/>
    </form>
    <% } %>
    <% if (canLockBills) { %>
    <form method="post" id="bill-lock-form">
        <% if (voucherFound) { %>
        <input type="hidden" name="voucher" value="${ui.encodeHtmlAttribute(voucher)}"/>
        <% } %>
        <input type="hidden" name="month" value="${ui.encodeHtmlAttribute(reportMonth)}"/>
        <input type="hidden" name="insuranceFilter" value="${ui.encodeHtmlAttribute(insuranceFilter)}"/>
        <input type="hidden" name="page" value="${page}"/>
        <div class="recon-lock-bar">
            <label>${ui.message("reconciliationapp.globalBill.lockReason")}
                <input name="reason" required="required"/>
            </label>
            <button class="confirm" type="submit">${ui.message("reconciliationapp.billReport.lockSelected")}</button>
        </div>
    <% } %>
    <div class="recon-table-wrap">
    <table class="recon-table recon-bill-report-table">
        <thead><tr>
            <% if (canLockBills) { %>
            <th class="recon-lock-col">
                <input type="checkbox" title="${ui.message('reconciliationapp.billReport.lockSelected')}"
                       onclick="var boxes = document.querySelectorAll('#bill-lock-form .recon-lock-bill'); for (var i = 0; i < boxes.length; i++) { boxes[i].checked = this.checked; }"/>
            </th>
            <% } %>
            <th>${ui.message("reconciliationapp.field.voucher")}</th>
            <th>${ui.message("reconciliationapp.field.name")}</th>
            <th>${ui.message("reconciliationapp.field.nid")}</th>
            <th>${ui.message("reconciliationapp.field.insurance")}</th>
            <th>${ui.message("reconciliationapp.field.admissionDate")}</th>
            <th>${ui.message("reconciliationapp.field.dischargeDate")}</th>
            <th>${ui.message("reconciliationapp.field.bill100")}</th>
            <th>${ui.message("reconciliationapp.field.insurance100")}</th>
            <th>${ui.message("reconciliationapp.field.billCopay")}</th>
            <th>${ui.message("reconciliationapp.field.insuranceCopay")}</th>
            <th>${ui.message("reconciliationapp.field.billRssb")}</th>
            <th>${ui.message("reconciliationapp.field.insuranceRssb")}</th>
            <th>${ui.message("reconciliationapp.field.locked")}</th>
        </tr></thead>
        <tbody>
        <% summaries.each { summary ->
            def mismatch = summary.amountsMismatch
            def mismatchTooltip = ''
            if (mismatch && canRefreshEtl) {
                def reasonLines = summary.mismatchReasons.collect { reason -> '- ' + ui.message(reason.code, reason.args) }
                mismatchTooltip = ([ui.message('reconciliationapp.mismatch.title') + ':'] + reasonLines).join('\n')
            }
            def refreshTooltip = ui.message('reconciliationapp.billReport.refreshEtl') + '\n\n' + mismatchTooltip
        %>
        <tr class="${mismatch ? 'recon-mismatch' : ''}">
            <% if (canLockBills) { %>
            <td class="recon-lock-col">
                <% if (!summary.recoveryLocked) { %>
                <input class="recon-lock-bill" type="checkbox" name="globalBillId" value="${summary.globalBillId}"/>
                <% } %>
            </td>
            <% } %>
            <td>
                <% def voucherLabel = ui.encodeHtmlContent(summary.voucherId ?: summary.globalBillId.toString()) %>
                <% if (checkerWaitsForLock && !summary.recoveryLocked) { %>
                <span class="recon-voucher-pending" title="${ui.message('reconciliationapp.globalBill.lockedRequired')}">${voucherLabel}</span>
                <% } else { %>
                <a href="${ui.pageLink('reconciliationapp', 'globalBill', [
                        globalBillId          : summary.globalBillId,
                        reportStartDate       : startDateValue,
                        reportEndDate         : endDateValue,
                        reportInsuranceFilter : insuranceFilter,
                        reportPage            : page
                ])}">${voucherLabel}</a>
                <% } %>
            </td>
            <td>${ui.encodeHtmlContent(summary.patientNames ?: summary.patientIdentifier ?: '')}</td>
            <td>${ui.encodeHtmlContent(summary.patientNid ?: '')}</td>
            <td>${ui.encodeHtmlContent(summary.insuranceName ?: '')}</td>
            <td>${summary.admissionDate ? ui.formatDatePretty(summary.admissionDate) : ''}</td>
            <td>${summary.dischargeDate ? ui.formatDatePretty(summary.dischargeDate) : ''}</td>
            <td>${summary.billTotal100}</td>
            <td>${summary.insuranceTotal100 != null ? summary.insuranceTotal100 : ''}</td>
            <td>${summary.billCoPayment}</td>
            <td>${summary.insuranceCoPayment != null ? summary.insuranceCoPayment : ''}</td>
            <td>${summary.billRssb}</td>
            <td>${summary.insuranceRssb != null ? summary.insuranceRssb : ''}</td>
            <td class="recon-actions-cell">
                <span class="${summary.recoveryLocked ? 'recon-locked' : 'recon-open'}">
                    ${summary.recoveryLocked ? ui.message('reconciliationapp.yes') : ui.message('reconciliationapp.no')}</span>
                <% if (canLockBills && !summary.recoveryLocked) { %>
                <button class="confirm recon-row-lock" type="submit" name="singleGlobalBillId"
                        value="${summary.globalBillId}"
                        title="${ui.message('reconciliationapp.billReport.lock')}"
                        aria-label="${ui.message('reconciliationapp.billReport.lock')}">
                    <i class="icon-lock"></i>
                </button>
                <% } %>
                <% if (canRefreshEtl && mismatch) { %>
                <button class="confirm recon-row-refresh" type="submit" form="bill-refresh-form"
                        name="refreshGlobalBillId" value="${summary.globalBillId}"
                        title="${ui.encodeHtmlAttribute(refreshTooltip)}"
                        aria-label="${ui.encodeHtmlAttribute(refreshTooltip)}">
                    <i class="icon-refresh"></i>
                </button>
                <% } %>
            </td>
        </tr>
        <% } %>
        <% if (!summaries) { %>
        <tr><td colspan="${canLockBills ? 14 : 13}">${ui.message("reconciliationapp.empty")}</td></tr>
        <% } %>
        </tbody>
    </table>
    </div>
    <% if (canLockBills) { %>
    </form>
    <% } %>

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
