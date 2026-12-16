<%
    def pageName = config.pageName
    def monthValue = config.monthValue ?: ''
    def insuranceFilter = config.insuranceFilter ?: ''
    def voucher = config.voucher ?: ''
    def voucherFound = config.voucherFound
    def voucherMessage = config.voucherMessage
    def popupId = pageName + '-voucher-popup'
    def inputId = pageName + '-voucher-input'
    def clearLink = ui.pageLink('reconciliationapp', pageName, [month: monthValue, insuranceFilter: insuranceFilter])
    def foundText = ui.message('reconciliationapp.voucherSearch.showing').replace('{0}', voucher)
%>
<% if (voucherFound) { %>
<p class="recon-voucher-banner">
    ${ui.encodeHtmlContent(foundText)}
    <a href="${clearLink}">${ui.message('reconciliationapp.voucherSearch.clear')}</a>
</p>
<% } %>
<div id="${popupId}" class="recon-voucher-overlay" style="display:none;">
    <form class="recon-voucher-dialog" method="get" role="dialog" aria-labelledby="${popupId}-title">
        <h3 id="${popupId}-title">${ui.message('reconciliationapp.voucherSearch.title')}</h3>
        <input type="hidden" name="month" value="${ui.encodeHtmlAttribute(monthValue)}"/>
        <input type="hidden" name="insuranceFilter" value="${ui.encodeHtmlAttribute(insuranceFilter)}"/>
        <label>${ui.message('reconciliationapp.voucherSearch.label')}
            <input id="${inputId}" type="text" name="voucher" required="required" autocomplete="off"
                   value="${ui.encodeHtmlAttribute(voucher)}"/>
        </label>
        <% if (voucherMessage) { %>
        <p class="recon-voucher-message">${ui.encodeHtmlContent(voucherMessage)}</p>
        <% } %>
        <div class="recon-voucher-buttons">
            <button type="button" class="cancel recon-voucher-close">${ui.message('reconciliationapp.voucherSearch.cancel')}</button>
            <button type="submit" class="confirm">${ui.message('reconciliationapp.voucherSearch.search')}</button>
        </div>
    </form>
</div>
<script>
    jq(function () {
        var popup = jq('#${popupId}');
        function openVoucherPopup() {
            popup.show();
            jq('#${inputId}').trigger('focus').trigger('select');
        }
        jq(document).on('click', '.recon-voucher-open', function (event) {
            event.preventDefault();
            openVoucherPopup();
        });
        popup.on('click', '.recon-voucher-close', function () {
            popup.hide();
        });
        popup.on('mousedown', function (event) {
            if (event.target === popup[0]) {
                popup.hide();
            }
        });
        jq(document).on('keydown', function (event) {
            if (event.key === 'Escape' && popup.is(':visible')) {
                popup.hide();
            }
        });
        <% if (voucherMessage) { %>
        openVoucherPopup();
        <% } %>
    });
</script>
