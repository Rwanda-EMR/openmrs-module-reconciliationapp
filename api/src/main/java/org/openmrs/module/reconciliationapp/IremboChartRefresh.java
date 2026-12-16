package org.openmrs.module.reconciliationapp;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.context.Context;

/**
 * Dashboard Irembo chart poll interval. Values outside 10–120 seconds are clamped.
 */
public final class IremboChartRefresh {

	public static final String GLOBAL_PROPERTY = "reconciliationapp.iremboChart.refreshSeconds";
	public static final int DEFAULT_SECONDS = 30;
	public static final int MIN_SECONDS = 10;
	public static final int MAX_SECONDS = 120;

	private IremboChartRefresh() {
	}

	public static int clamp(String raw) {
		if (StringUtils.isBlank(raw)) {
			return DEFAULT_SECONDS;
		}
		try {
			return clamp(Integer.parseInt(raw.trim()));
		}
		catch (NumberFormatException ex) {
			return DEFAULT_SECONDS;
		}
	}

	public static int clamp(int seconds) {
		if (seconds < MIN_SECONDS) {
			return MIN_SECONDS;
		}
		if (seconds > MAX_SECONDS) {
			return MAX_SECONDS;
		}
		return seconds;
	}

	public static int current() {
		String raw = Context.getAdministrationService().getGlobalProperty(GLOBAL_PROPERTY,
				String.valueOf(DEFAULT_SECONDS));
		return clamp(raw);
	}

	public static int save(String raw) {
		int seconds = clamp(raw);
		Context.getAdministrationService().setGlobalProperty(GLOBAL_PROPERTY, String.valueOf(seconds));
		return seconds;
	}
}
