package org.openmrs.module.reconciliationapp;

import org.apache.commons.lang.StringUtils;
import org.openmrs.User;
import org.openmrs.api.APIAuthenticationException;
import org.openmrs.api.context.Context;

public final class ReconciliationPrivilegeHelper {

	private ReconciliationPrivilegeHelper() {
	}

	public static boolean hasPrivilege(String privilege) {
		User user = Context.getAuthenticatedUser();
		return user != null && StringUtils.isNotBlank(privilege) && user.hasPrivilege(privilege);
	}

	public static boolean canLockBills() {
		User user = Context.getAuthenticatedUser();
		return user != null
				&& user.hasRole(ReconciliationAppActivator.ROLE_RECOVERY, true)
				&& hasPrivilege(ReconciliationAppActivator.PRIVILEGE_LOCK_BILL);
	}

	public static boolean canRefreshEtl() {
		User user = Context.getAuthenticatedUser();
		return user != null && user.hasRole(ReconciliationAppActivator.ROLE_RECOVERY, true);
	}

	/**
	 * A Checker who is not also Recovery and not a superuser. Their reports and bills are limited
	 * to assigned insurers.
	 */
	/**
	 * A Checker who is not also Recovery. They review bills only after Recovery has locked them.
	 */
	public static boolean checkerWaitsForLock() {
		User user = Context.getAuthenticatedUser();
		if (user == null || user.hasRole(ReconciliationAppActivator.ROLE_RECOVERY, true)) {
			return false;
		}
		return user.hasRole(ReconciliationAppActivator.ROLE_CHECKER, true);
	}

	public static boolean isRestrictedChecker() {
		User user = Context.getAuthenticatedUser();
		if (user == null || user.isSuperUser()) {
			return false;
		}
		return user.hasRole(ReconciliationAppActivator.ROLE_CHECKER, true)
				&& !user.hasRole(ReconciliationAppActivator.ROLE_RECOVERY, true);
	}

	public static boolean canMarkItems() {
		User user = Context.getAuthenticatedUser();
		return user != null
				&& user.hasRole(ReconciliationAppActivator.ROLE_CHECKER, true)
				&& hasPrivilege(ReconciliationAppActivator.PRIVILEGE_MARK_ITEMS);
	}

	public static void requireCanLockBills() {
		if (!canLockBills()) {
			throw new APIAuthenticationException(requiredPrivilegeMessage(ReconciliationAppActivator.PRIVILEGE_LOCK_BILL));
		}
	}

	public static void requireCanRefreshEtl() {
		if (!canRefreshEtl()) {
			throw new APIAuthenticationException(
					"You do not have permission to refresh report ETL data. Required role: "
							+ ReconciliationAppActivator.ROLE_RECOVERY);
		}
	}

	public static void requireCanMarkItems() {
		if (!canMarkItems()) {
			throw new APIAuthenticationException(requiredPrivilegeMessage(ReconciliationAppActivator.PRIVILEGE_MARK_ITEMS));
		}
	}

	public static boolean isSystemDeveloper() {
		User user = Context.getAuthenticatedUser();
		return user != null && user.hasRole(ReconciliationAppActivator.ROLE_SYSTEM_DEVELOPER, true);
	}

	public static void requireSystemDeveloper() {
		if (!isSystemDeveloper()) {
			throw new APIAuthenticationException(
					"You do not have permission to view Irembo HTTP logs. Required role: "
							+ ReconciliationAppActivator.ROLE_SYSTEM_DEVELOPER);
		}
	}

	public static void requirePrivilege(String privilege) {
		if (!hasPrivilege(privilege)) {
			throw new APIAuthenticationException(requiredPrivilegeMessage(privilege));
		}
	}

	public static String requiredPrivilegeMessage(String privilege) {
		return "You do not have permission to access this feature. Required privilege: " + privilege;
	}
}
