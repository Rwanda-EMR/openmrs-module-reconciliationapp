<%
    ui.decorateWith("appui", "standardEmrPage")
    ui.includeCss("reconciliationapp", "reconciliation.css")
%>
<script>
    var breadcrumbs = [
        { icon: "icon-home", link: '/' + OPENMRS_CONTEXT_PATH + '/index.htm' },
        { label: "${ui.message('reconciliationapp.dashboard.label')}", link: "${ui.pageLink('reconciliationapp', 'dashboard')}" },
        { label: "${ui.message('reconciliationapp.checkers.title')}" }
    ];
</script>
<div class="recon-page">
    ${ui.includeFragment("reconciliationapp", "reconciliation/reconNav", [activeTab: "checker"])}
    <h2>${ui.message("reconciliationapp.checkers.title")}</h2>
    <p>${ui.message("reconciliationapp.checkers.description")}</p>

    <% if (!checkers) { %>
    <p class="recon-notice">${ui.message("reconciliationapp.checkers.noUsers")}</p>
    <% } else { %>
    <form class="recon-filters" method="get">
        <label>${ui.message("reconciliationapp.checkers.user")}
            <select name="userId" onchange="this.form.submit()">
                <% checkers.each { checker -> %>
                <option value="${checker.userId}" ${checker.userId == selectedUserId ? 'selected' : ''}>
                    ${ui.encodeHtmlContent(checker.displayName)} (${ui.encodeHtmlContent(checker.username)})
                </option>
                <% } %>
            </select>
        </label>
    </form>

    <form method="post">
        <input type="hidden" name="userId" value="${selectedUserId}"/>
        <% if (!insurances) { %>
        <p class="recon-notice">${ui.message("reconciliationapp.checkers.noInsurances")}</p>
        <% } else { %>
        <div class="recon-insurance-list">
            <% insurances.each { insurance ->
                def label = insuranceLabels[insurance.insuranceId] ?: (insurance.name ?: '')
            %>
            <label>
                <input type="checkbox" name="insuranceId" value="${insurance.insuranceId}"
                       ${selectedInsuranceIds.contains(insurance.insuranceId) ? 'checked' : ''}/>
                ${ui.encodeHtmlContent(label)}
            </label>
            <% } %>
        </div>
        <button class="confirm" type="submit">${ui.message("reconciliationapp.checkers.save")}</button>
        <% } %>
    </form>
    <% } %>

    <h3>${ui.message("reconciliationapp.checkers.current")}</h3>
    <table class="recon-table">
        <thead><tr>
            <th>${ui.message("reconciliationapp.checkers.user")}</th>
            <th>${ui.message("reconciliationapp.field.insurance")}</th>
        </tr></thead>
        <tbody>
        <% if (!checkers) { %>
        <tr><td colspan="2">${ui.message("reconciliationapp.checkers.noUsers")}</td></tr>
        <% } else { %>
        <% checkers.each { checker -> %>
        <tr>
            <td><a href="${ui.pageLink('reconciliationapp', 'checker')}?userId=${checker.userId}">
                ${ui.encodeHtmlContent(checker.displayName)} (${ui.encodeHtmlContent(checker.username)})</a></td>
            <td>${checker.insurances ? ui.encodeHtmlContent(checker.insurances) : ui.message('reconciliationapp.checkers.none')}</td>
        </tr>
        <% } %>
        <% } %>
        </tbody>
    </table>
</div>
