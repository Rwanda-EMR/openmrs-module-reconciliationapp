package org.openmrs.module.reconciliationapp.api;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import org.apache.commons.lang.StringUtils;

/**
 * Hop-service ids that the Insurance Report classifies as imaging or procedures
 * before the name-based categories.
 */
public final class InsuranceCategoryServiceIds {

	private final Set<Integer> imagingServiceIds;

	private final Set<Integer> procedureServiceIds;

	public InsuranceCategoryServiceIds(Set<Integer> imagingServiceIds, Set<Integer> procedureServiceIds) {
		this.imagingServiceIds = copy(imagingServiceIds);
		this.procedureServiceIds = copy(procedureServiceIds);
	}

	public static InsuranceCategoryServiceIds fromCommaSeparated(String imaging, String procedures) {
		return new InsuranceCategoryServiceIds(parse(imaging), parse(procedures));
	}

	public boolean isImaging(Integer serviceId) {
		return serviceId != null && imagingServiceIds.contains(serviceId);
	}

	public boolean isProcedure(Integer serviceId) {
		return serviceId != null && procedureServiceIds.contains(serviceId);
	}

	private static Set<Integer> copy(Set<Integer> values) {
		if (values == null || values.isEmpty()) {
			return Collections.emptySet();
		}
		return Collections.unmodifiableSet(new LinkedHashSet<Integer>(values));
	}

	private static Set<Integer> parse(String value) {
		Set<Integer> ids = new LinkedHashSet<Integer>();
		if (StringUtils.isBlank(value)) {
			return ids;
		}
		for (String token : value.split(",")) {
			if (StringUtils.isBlank(token)) {
				continue;
			}
			try {
				ids.add(Integer.valueOf(token.trim()));
			}
			catch (NumberFormatException ex) {
				// A non-numeric token never matches FIND_IN_SET on a service id.
			}
		}
		return ids;
	}
}
