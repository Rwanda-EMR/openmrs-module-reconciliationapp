<%
    ui.decorateWith("appui", "standardEmrPage")
    ui.includeCss("reconciliationapp", "reconciliation.css")
    def groupsLink = ui.pageLink('reconciliationapp', 'insuranceGroups')
%>
<script>
    var breadcrumbs = [
        { icon: "icon-home", link: '/' + OPENMRS_CONTEXT_PATH + '/index.htm' },
        { label: "${ui.message('reconciliationapp.dashboard.label')}", link: "${ui.pageLink('reconciliationapp', 'dashboard')}" },
        { label: "${ui.message('reconciliationapp.insuranceGroups.title')}" }
    ];
</script>
<div class="recon-page">
    ${ui.includeFragment("reconciliationapp", "reconciliation/reconNav", [activeTab: "insuranceGroups"])}
    <h2>${ui.message("reconciliationapp.insuranceGroups.title")}</h2>
    <p>${ui.message("reconciliationapp.insuranceGroups.description")}</p>

    <table class="recon-table recon-group-table">
        <thead><tr>
            <th>${ui.message("reconciliationapp.insuranceGroups.name")}</th>
            <th>${ui.message("reconciliationapp.insuranceGroups.sortWeight")}</th>
            <th>${ui.message("reconciliationapp.insuranceGroups.members")}</th>
        </tr></thead>
        <tbody>
        <% if (!groups) { %>
        <tr><td colspan="3">${ui.message("reconciliationapp.insuranceGroups.none")}</td></tr>
        <% } %>
        <% groups.each { group -> %>
        <tr class="${selectedGroup && selectedGroup.id == group.id ? 'recon-selected-row' : ''}">
            <td><a href="${groupsLink}?groupId=${group.id}">${ui.encodeHtmlContent(group.name)}</a></td>
            <td>${group.sortWeight}</td>
            <td>${group.insuranceIds.size()}</td>
        </tr>
        <% } %>
        </tbody>
    </table>

    <form class="recon-filters" method="post">
        <input type="hidden" name="action" value="create"/>
        <label>${ui.message("reconciliationapp.insuranceGroups.newName")}
            <input type="text" name="name" maxlength="100" required/>
        </label>
        <label>${ui.message("reconciliationapp.insuranceGroups.sortWeight")}
            <input type="number" name="sortWeight" value="100" step="1"/>
        </label>
        <button class="confirm" type="submit">${ui.message("reconciliationapp.insuranceGroups.create")}</button>
    </form>

    <% if (selectedGroup) { %>
    <h3>${ui.encodeHtmlContent(selectedGroup.name)}</h3>
    <form class="recon-filters" method="post">
        <input type="hidden" name="action" value="save"/>
        <input type="hidden" name="groupId" value="${selectedGroup.id}"/>
        <label>${ui.message("reconciliationapp.insuranceGroups.name")}
            <input type="text" name="name" maxlength="100" required value="${ui.encodeHtmlAttribute(selectedGroup.name)}"/>
        </label>
        <label>${ui.message("reconciliationapp.insuranceGroups.sortWeight")}
            <input type="number" name="sortWeight" step="1" value="${selectedGroup.sortWeight}"/>
        </label>
        <button class="confirm" type="submit">${ui.message("reconciliationapp.insuranceGroups.rename")}</button>
    </form>

    <form method="post">
        <input type="hidden" name="action" value="members"/>
        <input type="hidden" name="groupId" value="${selectedGroup.id}"/>
        <p>${ui.message("reconciliationapp.insuranceGroups.membersHint")}</p>
        <% if (!insurances) { %>
        <p class="recon-notice">${ui.message("reconciliationapp.checkers.noInsurances")}</p>
        <% } else { %>
        <div class="recon-insurance-list">
            <% insurances.each { insurance ->
                def otherGroup = groupByInsurance[insurance.insuranceId]
                def inThisGroup = selectedInsuranceIds.contains(insurance.insuranceId)
            %>
            <label>
                <input type="checkbox" name="insuranceId" value="${insurance.insuranceId}" ${inThisGroup ? 'checked' : ''}/>
                ${ui.encodeHtmlContent(insurance.name ?: '')}
                <% if (otherGroup && !inThisGroup) { %>
                <span class="recon-muted">(${ui.encodeHtmlContent(otherGroup)})</span>
                <% } %>
            </label>
            <% } %>
        </div>
        <button class="confirm" type="submit">${ui.message("reconciliationapp.insuranceGroups.saveMembers")}</button>
        <% } %>
    </form>

    <form class="recon-filters" method="post"
          onsubmit="return confirm('${ui.encodeJavaScript(ui.message('reconciliationapp.insuranceGroups.retireConfirm'))}');">
        <input type="hidden" name="action" value="retire"/>
        <input type="hidden" name="groupId" value="${selectedGroup.id}"/>
        <label>${ui.message("reconciliationapp.insuranceGroups.retireReason")}
            <input type="text" name="reason" maxlength="255"/>
        </label>
        <button class="cancel" type="submit">${ui.message("reconciliationapp.insuranceGroups.retire")}</button>
    </form>
    <% } %>
</div>
