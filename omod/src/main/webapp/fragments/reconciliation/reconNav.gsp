<%
    def active = config.activeTab ?: ""
    def user = context.authenticatedUser
    def canConfigureCheckers = user != null && user.hasPrivilege("Task: reconciliationapp.configureCheckers")
    def canManageInsuranceGroups = user != null && user.hasPrivilege("Task: reconciliationapp.manageInsuranceGroups")
    def systemDeveloper = user != null && user.hasRole("System Developer", true)
    def checkerWaitsForLock = user != null && user.hasRole("Checker", true) && !user.hasRole("Recovery", true)
%>
<nav class="recon-nav">
    <% if (!checkerWaitsForLock) { %>
    <a class="${active == 'dashboard' ? 'active' : ''}"
       href="${ui.pageLink('reconciliationapp', 'dashboard')}">${ui.message('reconciliationapp.nav.dashboard')}</a>
    <% } %>
    <a class="${active == 'billReport' ? 'active' : ''}"
       href="${ui.pageLink('reconciliationapp', 'billReport')}">${ui.message('reconciliationapp.nav.billReport')}</a>
    <a class="${active == 'insuranceReport' ? 'active' : ''}"
       href="${ui.pageLink('reconciliationapp', 'insuranceReport')}">${ui.message('reconciliationapp.nav.insuranceReport')}</a>
    <% if (systemDeveloper) { %>
    <a class="${active == 'iremboHttp' ? 'active' : ''}"
       href="${ui.pageLink('reconciliationapp', 'iremboHttp')}">${ui.message('reconciliationapp.nav.irembo')}</a>
    <% } %>
    <% if (canConfigureCheckers) { %>
    <a class="${active == 'checker' ? 'active' : ''}"
       href="${ui.pageLink('reconciliationapp', 'checker')}">${ui.message('reconciliationapp.nav.checkers')}</a>
    <% } %>
    <% if (canManageInsuranceGroups) { %>
    <a class="${active == 'insuranceGroups' ? 'active' : ''}"
       href="${ui.pageLink('reconciliationapp', 'insuranceGroups')}">${ui.message('reconciliationapp.nav.insuranceGroups')}</a>
    <% } %>
</nav>
