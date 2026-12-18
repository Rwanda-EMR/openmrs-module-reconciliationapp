package org.openmrs.module.reconciliationapp;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.Privilege;
import org.openmrs.Role;
import org.openmrs.api.UserService;
import org.openmrs.api.context.Context;
import org.openmrs.module.BaseModuleActivator;

public class ReconciliationAppActivator extends BaseModuleActivator {

	private static final Log log = LogFactory.getLog(ReconciliationAppActivator.class);

	public static final String PRIVILEGE_DASHBOARD = "App: reconciliationapp.dashboard";
	public static final String PRIVILEGE_VIEW_REPORTS = "Task: reconciliationapp.viewReports";
	public static final String PRIVILEGE_VIEW_GLOBAL_BILL = "Task: reconciliationapp.viewGlobalBill";
	public static final String PRIVILEGE_LOCK = "Task: reconciliationapp.lock";
	public static final String PRIVILEGE_LOCK_BILL = "Task: reconciliationapp.lockBill";
	public static final String PRIVILEGE_MARK_ITEMS = "Task: reconciliationapp.markItems";
	public static final String PRIVILEGE_COMMENT = "Task: reconciliationapp.comment";
	public static final String PRIVILEGE_UNLOCK = "Task: reconciliationapp.unlock";
	public static final String PRIVILEGE_CONFIGURE_CHECKERS = "Task: reconciliationapp.configureCheckers";
	/** Same string as the billing module's BillingConstants.PRIVILEGE_MANAGE_INSURANCE_GROUPS. */
	public static final String PRIVILEGE_MANAGE_INSURANCE_GROUPS = "Task: reconciliationapp.manageInsuranceGroups";

	public static final String ROLE_CHECKER = "Checker";
	public static final String ROLE_RECOVERY = "Recovery";
	public static final String ROLE_SYSTEM_DEVELOPER = "System Developer";

	private static final String[] ALL_PRIVILEGES = {
			PRIVILEGE_DASHBOARD, PRIVILEGE_VIEW_REPORTS, PRIVILEGE_VIEW_GLOBAL_BILL,
			PRIVILEGE_LOCK, PRIVILEGE_LOCK_BILL, PRIVILEGE_MARK_ITEMS, PRIVILEGE_COMMENT, PRIVILEGE_UNLOCK,
			PRIVILEGE_CONFIGURE_CHECKERS, PRIVILEGE_MANAGE_INSURANCE_GROUPS
	};

	@Override
	public void started() {
		try {
			UserService userService = Context.getUserService();
			ensureRole(userService, ROLE_CHECKER, new String[] {
					PRIVILEGE_DASHBOARD, PRIVILEGE_VIEW_REPORTS, PRIVILEGE_VIEW_GLOBAL_BILL,
					PRIVILEGE_MARK_ITEMS, PRIVILEGE_COMMENT
			});
			ensureRole(userService, ROLE_RECOVERY, new String[] {
					PRIVILEGE_DASHBOARD, PRIVILEGE_VIEW_REPORTS, PRIVILEGE_VIEW_GLOBAL_BILL,
					PRIVILEGE_LOCK, PRIVILEGE_LOCK_BILL, PRIVILEGE_COMMENT, PRIVILEGE_CONFIGURE_CHECKERS,
					PRIVILEGE_MANAGE_INSURANCE_GROUPS
			});
			grantPrivileges(userService, "System Developer", ALL_PRIVILEGES);
			grantPrivileges(userService, "System Administrator", ALL_PRIVILEGES);
		}
		catch (Exception ex) {
			log.error("Unable to initialize reconciliation roles and privileges", ex);
		}
		super.started();
	}

	private void ensureRole(UserService userService, String roleName, String[] privilegeNames) {
		Role role = userService.getRole(roleName);
		if (role == null) {
			role = new Role(roleName);
			role.setDescription(roleName + " role for the Reconciliation App");
			userService.saveRole(role);
		}
		grantPrivileges(userService, roleName, privilegeNames);
	}

	private void grantPrivileges(UserService userService, String roleName, String[] privilegeNames) {
		Role role = userService.getRole(roleName);
		if (role == null) {
			log.warn("Role not found: " + roleName);
			return;
		}
		Set<String> uniqueNames = new LinkedHashSet<String>(Arrays.asList(privilegeNames));
		boolean changed = false;
		for (String privilegeName : uniqueNames) {
			Privilege privilege = userService.getPrivilege(privilegeName);
			if (privilege != null && (role.getPrivileges() == null || !role.getPrivileges().contains(privilege))) {
				role.addPrivilege(privilege);
				changed = true;
			}
		}
		if (changed) {
			userService.saveRole(role);
		}
	}
}
