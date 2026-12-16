package org.openmrs.module.reconciliationapp.api;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Insurers a user may see in reconciliation. An unrestricted scope (Recovery, superuser, or anyone
 * who is not a Checker) imposes no filter. A restricted Checker may see assigned insurers, plus every
 * member of a Recovery insurance group when at least one assigned insurer belongs to it.
 */
public class InsuranceScope {

	private static final String GROUP_PREFIX = "group:";
	private static final String CATEGORY_PREFIX = "category:";
	private static final String ID_PREFIX = "id:";

	private final boolean restricted;
	private final Set<Integer> assignedInsuranceIds;
	private final Set<Integer> groupIds;
	private final Set<String> groupNames;
	private final Set<Integer> allowedInsuranceIds;

	/**
	 * @param groupNames upper-case names of the visible groups, so legacy {@code category:NAME} links still match
	 */
	public InsuranceScope(boolean restricted, Set<Integer> assignedInsuranceIds, Set<Integer> groupIds,
			Set<String> groupNames, Set<Integer> allowedInsuranceIds) {
		this.restricted = restricted;
		this.assignedInsuranceIds = copy(assignedInsuranceIds);
		this.groupIds = copy(groupIds);
		this.groupNames = groupNames == null ? Collections.<String>emptySet()
				: Collections.unmodifiableSet(new HashSet<String>(groupNames));
		this.allowedInsuranceIds = copy(allowedInsuranceIds);
	}

	public static InsuranceScope unrestricted() {
		return new InsuranceScope(false, null, null, null, null);
	}

	public boolean isRestricted() {
		return restricted;
	}

	public Set<Integer> getAssignedInsuranceIds() {
		return assignedInsuranceIds;
	}

	public Set<Integer> getGroupIds() {
		return groupIds;
	}

	public Set<Integer> getAllowedInsuranceIds() {
		return allowedInsuranceIds;
	}

	/**
	 * Blank means "all insurances" (still limited to {@link #getAllowedInsuranceIds()} when restricted).
	 * A group value is allowed only when that group is visible. An insurer id is allowed only
	 * when it is directly assigned.
	 */
	public boolean allowsFilter(String filterValue) {
		if (!restricted) {
			return true;
		}
		if (filterValue == null || filterValue.trim().isEmpty()) {
			return true;
		}
		String value = filterValue.trim();
		if (hasPrefix(value, GROUP_PREFIX)) {
			Integer groupId = parse(value.substring(GROUP_PREFIX.length()));
			return groupId != null && groupIds.contains(groupId);
		}
		if (hasPrefix(value, CATEGORY_PREFIX)) {
			return groupNames.contains(value.substring(CATEGORY_PREFIX.length()).trim().toUpperCase(Locale.ROOT));
		}
		if (hasPrefix(value, ID_PREFIX)) {
			value = value.substring(ID_PREFIX.length());
		}
		Integer insuranceId = parse(value);
		return insuranceId != null && assignedInsuranceIds.contains(insuranceId);
	}

	public boolean allowsInsurance(Integer insuranceId) {
		if (!restricted) {
			return true;
		}
		return insuranceId != null && allowedInsuranceIds.contains(insuranceId);
	}

	private static boolean hasPrefix(String value, String prefix) {
		return value.length() > prefix.length() && value.substring(0, prefix.length()).equalsIgnoreCase(prefix);
	}

	private static Integer parse(String value) {
		try {
			return Integer.valueOf(value.trim());
		}
		catch (NumberFormatException ex) {
			return null;
		}
	}

	private static Set<Integer> copy(Set<Integer> values) {
		return values == null ? Collections.<Integer>emptySet() : Collections.unmodifiableSet(new HashSet<Integer>(values));
	}
}
