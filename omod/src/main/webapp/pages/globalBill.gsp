<%
    ui.decorateWith("appui", "standardEmrPage")
    ui.includeCss("reconciliationapp", "reconciliation.css")
    def locked = globalBill.recoveryLocked == true
    def statusLabels = [
            ELIGIBLE    : ui.message("reconciliationapp.status.eligible"),
            NOT_ELIGIBLE: ui.message("reconciliationapp.status.notEligible"),
            OVER_BILLED : ui.message("reconciliationapp.status.overBilled")
    ]
    def billReportReturnLink = ui.pageLink("reconciliationapp", "billReport")
    def queryIdx = billReportReturnLink.indexOf('?')
    if (queryIdx >= 0) {
        billReportReturnLink = billReportReturnLink.substring(0, queryIdx)
    }
    def queryParts = []
    if (returnStartDate) {
        queryParts << ('startDate=' + java.net.URLEncoder.encode(returnStartDate.toString(), 'UTF-8'))
    }
    if (returnEndDate) {
        queryParts << ('endDate=' + java.net.URLEncoder.encode(returnEndDate.toString(), 'UTF-8'))
    }
    if (returnInsuranceFilter) {
        queryParts << ('insuranceFilter=' + java.net.URLEncoder.encode(returnInsuranceFilter.toString(), 'UTF-8'))
    }
    if (returnPage) {
        queryParts << ('page=' + java.net.URLEncoder.encode(returnPage.toString(), 'UTF-8'))
    }
    if (queryParts) {
        billReportReturnLink = billReportReturnLink + '?' + queryParts.join('&')
    }
%>
<script>
    var breadcrumbs = [
        { icon: "icon-home", link: '/' + OPENMRS_CONTEXT_PATH + '/index.htm' },
        { label: "${ui.message('reconciliationapp.billReport.title')}", link: "${ui.encodeJavaScript(billReportReturnLink)}" },
        { label: "${ui.encodeJavaScript(globalBill.billIdentifier ?: globalBill.globalBillId.toString())}" }
    ];
</script>
<div class="recon-page">
    ${ui.includeFragment("reconciliationapp", "reconciliation/reconNav", [activeTab: ""])}
    <div class="recon-heading">
        <div>
            <a class="recon-back-link" href="${billReportReturnLink}">
                <i class="icon-arrow-left"></i> ${ui.message("reconciliationapp.globalBill.backToReport")}</a>
            <h2>${ui.message("reconciliationapp.globalBill.title")}: ${ui.encodeHtmlContent(globalBill.billIdentifier ?: globalBill.globalBillId.toString())}</h2>
        </div>
        <div class="recon-heading-actions">
            <span class="${locked ? 'recon-status recon-locked' : 'recon-status recon-open'}">
                ${locked ? ui.message('reconciliationapp.globalBill.locked') : ui.message('reconciliationapp.globalBill.open')}
            </span>
            <% if (canRefreshEtl && headerIncomplete) { %>
            <form method="post" class="recon-inline-form recon-header-refresh">
                <input type="hidden" name="globalBillId" value="${globalBill.globalBillId}"/>
                <input type="hidden" name="action" value="refresh"/>
                <input type="hidden" name="reportStartDate" value="${ui.encodeHtmlAttribute(returnStartDate)}"/>
                <input type="hidden" name="reportEndDate" value="${ui.encodeHtmlAttribute(returnEndDate)}"/>
                <input type="hidden" name="reportInsuranceFilter" value="${ui.encodeHtmlAttribute(returnInsuranceFilter)}"/>
                <input type="hidden" name="reportPage" value="${ui.encodeHtmlAttribute(returnPage)}"/>
                <button class="confirm recon-row-refresh" type="submit"
                        title="${ui.message('reconciliationapp.billReport.refreshEtl')}"
                        aria-label="${ui.message('reconciliationapp.billReport.refreshEtl')}">
                    <i class="icon-refresh"></i>
                </button>
            </form>
            <% } %>
        </div>
    </div>

    <div class="recon-info-cards">
        <section class="recon-info-card">
            <h3>${ui.message("reconciliationapp.globalBill.patientCard")}</h3>
            <dl>
                <div><dt>${ui.message("reconciliationapp.field.patientId")}</dt><dd>${ui.encodeHtmlContent(billHeader?.patientId ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.patient")}</dt><dd>${ui.encodeHtmlContent(billHeader?.patientNames ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.patientNid")}</dt><dd>${ui.encodeHtmlContent(billHeader?.patientNid ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.patientDob")}</dt><dd>${billHeader?.patientDob ? ui.formatDatePretty(billHeader.patientDob) : ''}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.patientGender")}</dt><dd>${ui.encodeHtmlContent(billHeader?.patientGender ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.insurance")}</dt><dd>${ui.encodeHtmlContent(billHeader?.insuranceName ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.socialRegistry")}</dt><dd>${ui.encodeHtmlContent(billHeader?.socialRegistryLevel ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.householdNid")}</dt><dd>${ui.encodeHtmlContent(billHeader?.householdHeadNid ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.cardNumber")}</dt><dd>${ui.encodeHtmlContent(billHeader?.cardNumber ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.patientPhone")}</dt><dd>${ui.encodeHtmlContent(billHeader?.patientPhoneNumber ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.paymentPhone")}</dt><dd>${ui.encodeHtmlContent(billHeader?.paymentPhoneNumber ?: '')}</dd></div>
            </dl>
        </section>
        <section class="recon-info-card">
            <h3>${ui.message("reconciliationapp.globalBill.providerCard")}</h3>
            <dl>
                <div><dt>${ui.message("reconciliationapp.field.providerName")}</dt><dd>${ui.encodeHtmlContent(billHeader?.providerName ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.providerQualification")}</dt><dd>${ui.encodeHtmlContent(billHeader?.providerQualification ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.providerPhone")}</dt><dd>${ui.encodeHtmlContent(billHeader?.providerPhoneNumber ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.providerRegistration")}</dt><dd>${ui.encodeHtmlContent(billHeader?.providerRegistrationNumber ?: '')}</dd></div>
            </dl>
        </section>
        <section class="recon-info-card">
            <h3>${ui.message("reconciliationapp.globalBill.clinicalCard")}</h3>
            <dl>
                <div><dt>${ui.message("reconciliationapp.field.primaryDiagnosis")}</dt><dd>${ui.encodeHtmlContent(billHeader?.primaryWorkingDiagnosis ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.confirmedByLab")}</dt><dd>${ui.encodeHtmlContent(billHeader?.primaryConfirmedByLabImaging ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.icd11")}</dt><dd>${ui.encodeHtmlContent(billHeader?.icd11Code ?: '')}</dd></div>
                <div><dt>${ui.message("reconciliationapp.field.transferId")}</dt><dd>
                    <% if (billHeader?.transferId) { %>
                    <span class="recon-transfer-ready">${ui.message("reconciliationapp.globalBill.transferReady")}</span>
                    <button type="button" class="recon-copy-btn" data-copy="${ui.encodeHtmlAttribute(billHeader.transferId)}"
                            title="${ui.message('reconciliationapp.globalBill.copyTransferId')}"
                            aria-label="${ui.message('reconciliationapp.globalBill.copyTransferId')}">
                        <i class="icon-copy"></i>
                    </button>
                    <span class="recon-copy-status" aria-live="polite"></span>
                    <% } %>
                </dd></div>
                <div><dt>${ui.message("reconciliationapp.field.transferValidity")}</dt><dd>${ui.encodeHtmlContent(billHeader?.transferValidity ?: '')}</dd></div>
            </dl>
        </section>
    </div>

    <% if (locked) { %>
    <div class="recon-notice">
        ${ui.message("reconciliationapp.globalBill.lockReason")}: ${ui.encodeHtmlContent(globalBill.recoveryLockReason ?: '')}
        <% if (globalBill.recoveryLockedBy) { %>
            — ${ui.encodeHtmlContent(globalBill.recoveryLockedBy.username)}
        <% } %>
    </div>
    <% } %>

    <% if (canLock && !locked) { %>
    <form method="post" class="recon-lock-row">
        <input type="hidden" name="globalBillId" value="${globalBill.globalBillId}"/>
        <input type="hidden" name="action" value="lock"/>
        <input type="hidden" name="reportStartDate" value="${ui.encodeHtmlAttribute(returnStartDate)}"/>
        <input type="hidden" name="reportEndDate" value="${ui.encodeHtmlAttribute(returnEndDate)}"/>
        <input type="hidden" name="reportInsuranceFilter" value="${ui.encodeHtmlAttribute(returnInsuranceFilter)}"/>
        <input type="hidden" name="reportPage" value="${ui.encodeHtmlAttribute(returnPage)}"/>
        <input required name="reason" placeholder="${ui.message('reconciliationapp.globalBill.lockReason')}"/>
        <button class="confirm" type="submit"><i class="icon-lock"></i> ${ui.message("reconciliationapp.globalBill.lock")}</button>
    </form>
    <% } %>
    <% if (canUnlock && locked) { %>
    <form method="post" class="recon-lock-row">
        <input type="hidden" name="globalBillId" value="${globalBill.globalBillId}"/>
        <input type="hidden" name="action" value="unlock"/>
        <input type="hidden" name="reportStartDate" value="${ui.encodeHtmlAttribute(returnStartDate)}"/>
        <input type="hidden" name="reportEndDate" value="${ui.encodeHtmlAttribute(returnEndDate)}"/>
        <input type="hidden" name="reportInsuranceFilter" value="${ui.encodeHtmlAttribute(returnInsuranceFilter)}"/>
        <input type="hidden" name="reportPage" value="${ui.encodeHtmlAttribute(returnPage)}"/>
        <input required name="reason" placeholder="${ui.message('reconciliationapp.globalBill.unlockReason')}"/>
        <button type="submit"><i class="icon-unlock"></i> ${ui.message("reconciliationapp.globalBill.unlock")}</button>
    </form>
    <% } %>

    <h3>${ui.message("reconciliationapp.globalBill.items")}</h3>
    <table class="recon-table">
        <thead><tr>
            <th>ID</th>
            <th>${ui.message("reconciliationapp.field.service")}</th>
            <th>${ui.message("reconciliationapp.field.date")}</th>
            <th>${ui.message("reconciliationapp.field.quantity")}</th>
            <th>${ui.message("reconciliationapp.field.amount")}</th>
            <th>${ui.message("reconciliationapp.field.insuranceDue")}</th>
            <th>${ui.message("reconciliationapp.field.patientDue")}</th>
            <th>${ui.message("reconciliationapp.field.adjustment")}</th>
        </tr></thead>
        <tbody>
        <% if (!billItemRows || billItemRows.isEmpty()) { %>
        <tr><td colspan="8">${ui.message("reconciliationapp.empty")}</td></tr>
        <% } else { billItemRows.each { row -> %>
        <% if (row.item) {
            def item = row.item
            def adjustment = adjustmentsByItem[item.patientServiceBillId]
            def serviceName = item.service?.facilityServicePrice?.name ?: item.serviceOther ?: ''
        %>
        <tr>
            <td>${item.patientServiceBillId}</td>
            <td>${ui.encodeHtmlContent(serviceName)}</td>
            <td>${item.serviceDate ? ui.formatDatePretty(item.serviceDate) : ''}</td>
            <td>${item.quantity}</td>
            <td>${row.amountText ?: ''}</td>
            <td>${row.insuranceDueText ?: ''}</td>
            <td>${row.patientDueText ?: ''}</td>
            <td>
                <% if (adjustment) { %>
                    <a href="#" class="recon-verified-link"
                       data-service="${ui.encodeHtmlAttribute(serviceName)}"
                       data-amount="${row.amountText ?: ''}"
                       data-status="${ui.encodeHtmlAttribute(statusLabels[adjustment.status] ?: adjustment.status)}"
                       data-adjusted="${adjustment.adjustedAmount != null ? adjustment.adjustedAmount : ''}"
                       data-comment="${ui.encodeHtmlAttribute(adjustment.comment ?: '')}"
                       data-adjustment-id="${adjustment.adjustmentId}">
                        <i class="icon-ok"></i> ${ui.message("reconciliationapp.globalBill.verified")}</a>
                <% } else if (canMark && locked) { %>
                    <a href="#" class="recon-verify-link"
                       data-item-id="${item.patientServiceBillId}"
                       data-service="${ui.encodeHtmlAttribute(serviceName)}"
                       data-amount="${row.amountText ?: ''}">
                        <i class="icon-check"></i> ${ui.message("reconciliationapp.globalBill.verify")}</a>
                <% } else { %>—<% } %>
            </td>
        </tr>
        <% } else { %>
        <tr class="${row.rowClass}">
            <td colspan="4">${ui.message(row.messageKey)}</td>
            <td>${row.amountText ?: ''}</td>
            <td>${row.insuranceDueText ?: ''}</td>
            <td>${row.patientDueText ?: ''}</td>
            <td></td>
        </tr>
        <% } %>
        <% } } %>
        </tbody>
    </table>
</div>

<div class="recon-modal-backdrop" id="recon-verified-modal" role="dialog" aria-modal="true" aria-labelledby="recon-verified-title">
    <div class="recon-modal">
        <h3 id="recon-verified-title">${ui.message("reconciliationapp.globalBill.verifiedTitle")}</h3>
        <div class="recon-modal-item">
            <div id="recon-verified-service"></div>
            <div>${ui.message("reconciliationapp.globalBill.billedAmount")}: <span id="recon-verified-amount"></span></div>
        </div>
        <dl class="recon-verified-details">
            <div>
                <dt>${ui.message("reconciliationapp.globalBill.adjustmentReason")}</dt>
                <dd id="recon-verified-status"></dd>
            </div>
            <div id="recon-verified-adjusted-row" style="display: none;">
                <dt>${ui.message("reconciliationapp.globalBill.newAcceptedAmount")}</dt>
                <dd id="recon-verified-adjusted"></dd>
            </div>
            <div id="recon-verified-comment-row" style="display: none;">
                <dt>${ui.message("reconciliationapp.globalBill.comment")}</dt>
                <dd id="recon-verified-comment"></dd>
            </div>
        </dl>
        <div class="recon-modal-actions">
            <button type="button" class="cancel" id="recon-verified-close">${ui.message("reconciliationapp.globalBill.cancel")}</button>
            <% if (canMark && locked) { %>
            <form method="post" id="recon-unmark-form" class="recon-inline-form">
                <input type="hidden" name="globalBillId" value="${globalBill.globalBillId}"/>
                <input type="hidden" name="action" value="unmark"/>
                <input type="hidden" name="adjustmentId" id="recon-unmark-id"/>
                <input type="hidden" name="reason" value="Mark removed by checker"/>
                <input type="hidden" name="reportStartDate" value="${ui.encodeHtmlAttribute(returnStartDate)}"/>
                <input type="hidden" name="reportEndDate" value="${ui.encodeHtmlAttribute(returnEndDate)}"/>
                <input type="hidden" name="reportInsuranceFilter" value="${ui.encodeHtmlAttribute(returnInsuranceFilter)}"/>
                <input type="hidden" name="reportPage" value="${ui.encodeHtmlAttribute(returnPage)}"/>
                <button type="submit" class="cancel">${ui.message("reconciliationapp.globalBill.clearVerification")}</button>
            </form>
            <% } %>
        </div>
    </div>
</div>

<% if (canMark && locked) { %>
<div class="recon-modal-backdrop" id="recon-verify-modal" role="dialog" aria-modal="true" aria-labelledby="recon-verify-title">
    <form method="post" class="recon-modal" id="recon-verify-form">
        <h3 id="recon-verify-title">${ui.message("reconciliationapp.globalBill.verifyTitle")}</h3>
        <div class="recon-modal-item">
            <div id="recon-verify-service"></div>
            <div>${ui.message("reconciliationapp.globalBill.billedAmount")}: <span id="recon-verify-amount"></span></div>
        </div>
        <input type="hidden" name="globalBillId" value="${globalBill.globalBillId}"/>
        <input type="hidden" name="action" value="mark"/>
        <input type="hidden" name="patientServiceBillId" id="recon-verify-item"/>
        <input type="hidden" name="reportStartDate" value="${ui.encodeHtmlAttribute(returnStartDate)}"/>
        <input type="hidden" name="reportEndDate" value="${ui.encodeHtmlAttribute(returnEndDate)}"/>
        <input type="hidden" name="reportInsuranceFilter" value="${ui.encodeHtmlAttribute(returnInsuranceFilter)}"/>
        <input type="hidden" name="reportPage" value="${ui.encodeHtmlAttribute(returnPage)}"/>
        <label>${ui.message("reconciliationapp.globalBill.adjustmentReason")}
            <select name="status" id="recon-verify-status" required>
                <option value=""></option>
                <option value="ELIGIBLE">${ui.message("reconciliationapp.status.eligible")}</option>
                <option value="NOT_ELIGIBLE">${ui.message("reconciliationapp.status.notEligible")}</option>
                <option value="OVER_BILLED">${ui.message("reconciliationapp.status.overBilled")}</option>
            </select>
        </label>
        <label id="recon-verify-amount-field" style="display: none;">${ui.message("reconciliationapp.globalBill.newAcceptedAmount")}
            <input name="adjustedAmount" id="recon-verify-adjusted" type="number" step="0.01" min="0"/>
        </label>
        <label>${ui.message("reconciliationapp.globalBill.commentOptional")}
            <textarea name="comment" rows="3"></textarea>
        </label>
        <div class="recon-modal-actions">
            <button type="button" class="cancel" id="recon-verify-cancel">${ui.message("reconciliationapp.globalBill.cancel")}</button>
            <button type="submit" class="confirm">${ui.message("reconciliationapp.globalBill.save")}</button>
        </div>
    </form>
</div>
<% } %>

<script>
    (function () {
        var copiedLabel = "${ui.encodeJavaScript(ui.message('reconciliationapp.globalBill.copied'))}";
        function fallbackCopy(text) {
            var area = document.createElement('textarea');
            area.value = text;
            area.setAttribute('readonly', '');
            area.style.position = 'absolute';
            area.style.left = '-9999px';
            document.body.appendChild(area);
            area.select();
            try {
                document.execCommand('copy');
            } finally {
                document.body.removeChild(area);
            }
        }
        var copyButtons = document.querySelectorAll('.recon-copy-btn');
        for (var c = 0; c < copyButtons.length; c++) {
            copyButtons[c].addEventListener('click', function () {
                var text = this.getAttribute('data-copy');
                var status = this.parentNode.querySelector('.recon-copy-status');
                function done() {
                    if (status) {
                        status.textContent = copiedLabel;
                        setTimeout(function () { status.textContent = ''; }, 2000);
                    }
                }
                if (navigator.clipboard && window.isSecureContext) {
                    navigator.clipboard.writeText(text).then(done, function () {
                        fallbackCopy(text);
                        done();
                    });
                } else {
                    fallbackCopy(text);
                    done();
                }
            });
        }

        function bindBackdropClose(modal, closeFn) {
            modal.addEventListener('click', function (event) {
                if (event.target === modal) {
                    closeFn();
                }
            });
        }

        var verifiedModal = document.getElementById('recon-verified-modal');
        function closeVerified() {
            verifiedModal.classList.remove('open');
        }
        var verifiedLinks = document.querySelectorAll('.recon-verified-link');
        for (var v = 0; v < verifiedLinks.length; v++) {
            verifiedLinks[v].addEventListener('click', function (event) {
                event.preventDefault();
                document.getElementById('recon-verified-service').textContent = this.getAttribute('data-service');
                document.getElementById('recon-verified-amount').textContent = this.getAttribute('data-amount');
                document.getElementById('recon-verified-status').textContent = this.getAttribute('data-status');
                var adjusted = this.getAttribute('data-adjusted');
                var adjustedRow = document.getElementById('recon-verified-adjusted-row');
                if (adjusted) {
                    document.getElementById('recon-verified-adjusted').textContent = adjusted;
                    adjustedRow.style.display = 'grid';
                } else {
                    adjustedRow.style.display = 'none';
                }
                var comment = this.getAttribute('data-comment');
                var commentRow = document.getElementById('recon-verified-comment-row');
                if (comment) {
                    document.getElementById('recon-verified-comment').textContent = comment;
                    commentRow.style.display = 'grid';
                } else {
                    commentRow.style.display = 'none';
                }
                var unmarkId = document.getElementById('recon-unmark-id');
                if (unmarkId) {
                    unmarkId.value = this.getAttribute('data-adjustment-id');
                }
                verifiedModal.classList.add('open');
            });
        }
        document.getElementById('recon-verified-close').addEventListener('click', closeVerified);
        bindBackdropClose(verifiedModal, closeVerified);

        var modal = document.getElementById('recon-verify-modal');
        if (modal) {
            var form = document.getElementById('recon-verify-form');
            var status = document.getElementById('recon-verify-status');
            var amountField = document.getElementById('recon-verify-amount-field');
            var adjusted = document.getElementById('recon-verify-adjusted');

            function toggleAmount() {
                var overBilled = status.value === 'OVER_BILLED';
                amountField.style.display = overBilled ? 'block' : 'none';
                adjusted.required = overBilled;
                if (!overBilled) {
                    adjusted.value = '';
                }
            }

            function close() {
                modal.classList.remove('open');
            }

            var links = document.querySelectorAll('.recon-verify-link');
            for (var i = 0; i < links.length; i++) {
                links[i].addEventListener('click', function (event) {
                    event.preventDefault();
                    form.reset();
                    document.getElementById('recon-verify-item').value = this.getAttribute('data-item-id');
                    document.getElementById('recon-verify-service').textContent = this.getAttribute('data-service');
                    document.getElementById('recon-verify-amount').textContent = this.getAttribute('data-amount');
                    toggleAmount();
                    modal.classList.add('open');
                    status.focus();
                });
            }

            status.addEventListener('change', toggleAmount);
            document.getElementById('recon-verify-cancel').addEventListener('click', close);
            bindBackdropClose(modal, close);
        }

        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') {
                closeVerified();
                if (modal) {
                    modal.classList.remove('open');
                }
            }
        });
    })();
</script>
