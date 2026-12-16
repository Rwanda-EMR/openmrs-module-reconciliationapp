<%
    def pickerId = config.pickerId
    def formId = config.formId
    def monthValue = config.monthValue
    def selectedYear = config.selectedYear
    def selectedMonth = config.selectedMonth
    def years = config.years
    def monthNames = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
    def monthNamesJs = monthNames.collect { "'" + it + "'" }.join(', ')
    def minYear = years ? years.last() : selectedYear
    def maxYear = years ? years.first() : selectedYear
    def buttonId = pickerId + '-button'
    def popupId = pickerId + '-popup'
    def labelId = pickerId + '-label'
    def yearId = pickerId + '-year'
    def prevId = pickerId + '-year-prev'
    def nextId = pickerId + '-year-next'
    def gridId = pickerId + '-grid'
    def valueId = pickerId + '-value'
%>
<div class="recon-month-filter">
    <span>${ui.message("reconciliationapp.dashboard.month")}</span>
    <div class="recon-month-picker">
        <button type="button" id="${buttonId}" class="recon-month-button">
            <span id="${labelId}"></span>
            <i class="icon-calendar"></i>
        </button>
        <div id="${popupId}" class="recon-month-popup" style="display:none;">
            <div class="recon-month-popup-year">
                <button type="button" id="${prevId}" aria-label="Previous year">&lsaquo;</button>
                <span id="${yearId}"></span>
                <button type="button" id="${nextId}" aria-label="Next year">&rsaquo;</button>
            </div>
            <div id="${gridId}" class="recon-month-grid">
                <% monthNames.eachWithIndex { name, index -> %>
                <button type="button" data-month="${index + 1}">${name.substring(0, 3)}</button>
                <% } %>
            </div>
        </div>
    </div>
<input type="hidden" id="${valueId}" name="month" value="${ui.encodeHtmlAttribute(monthValue)}"/>
<script>
    jq(function () {
        var monthNames = [${monthNamesJs}];
        var year = ${selectedYear};
        var month = ${selectedMonth};
        var minYear = ${minYear};
        var maxYear = ${maxYear};
        function selectedMonth() {
            var value = month < 10 ? '0' + month : String(month);
            return year + '-' + value;
        }
        function paint() {
            jq('#${labelId}').text(monthNames[month - 1] + ' ' + year);
            jq('#${yearId}').text(year);
            jq('#${gridId} button').each(function () {
                jq(this).toggleClass('selected', parseInt(jq(this).attr('data-month'), 10) === month);
            });
            jq('#${prevId}').prop('disabled', year <= minYear);
            jq('#${nextId}').prop('disabled', year >= maxYear);
        }
        var popup = jq('#${popupId}');
        var button = jq('#${buttonId}');
        function placePopup() {
            var rect = button[0].getBoundingClientRect();
            popup.css({
                position: 'fixed',
                left: rect.left + 'px',
                top: (rect.bottom + 4) + 'px',
                zIndex: 5000
            });
        }
        button.off('mousedown.reconMonth').on('mousedown.reconMonth', function (event) {
            event.preventDefault();
            event.stopPropagation();
            if (popup.is(':visible')) {
                popup.hide();
            } else {
                placePopup();
                popup.show();
            }
        });
        jq('#${prevId}').on('click', function (event) {
            event.preventDefault();
            event.stopPropagation();
            if (year > minYear) {
                year -= 1;
                paint();
            }
        });
        jq('#${nextId}').on('click', function (event) {
            event.preventDefault();
            event.stopPropagation();
            if (year < maxYear) {
                year += 1;
                paint();
            }
        });
        jq('#${gridId}').on('click', 'button', function (event) {
            event.preventDefault();
            event.stopPropagation();
            month = parseInt(jq(this).attr('data-month'), 10);
            paint();
            jq('#${valueId}').val(selectedMonth());
            popup.hide();
            jq('#${formId}').trigger('submit');
        });
        jq(document).off('mousedown.reconMonth').on('mousedown.reconMonth', function (event) {
            if (!popup.is(':visible')) {
                return;
            }
            if (jq(event.target).closest('#${buttonId}, #${popupId}').length) {
                return;
            }
            popup.hide();
        });
        popup.on('mousedown', function (event) {
            event.stopPropagation();
        });
        paint();
    });
</script>
</div>
