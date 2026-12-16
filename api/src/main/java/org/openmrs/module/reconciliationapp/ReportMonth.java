package org.openmrs.module.reconciliationapp;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

/**
 * One calendar month for the Bill Report and Insurance Report. The screens pick a month; the
 * queries use the first instant of that month through the last.
 */
public final class ReportMonth {

	private static final Pattern MONTH = Pattern.compile("\\d{4}-(0[1-9]|1[0-2])");

	private final Date start;
	private final Date end;
	private final int year;
	private final int month;
	private final String value;
	private final List<Integer> years;

	private ReportMonth(Date start, Date end, int year, int month, String value, List<Integer> years) {
		this.start = start;
		this.end = end;
		this.year = year;
		this.month = month;
		this.value = value;
		this.years = years;
	}

	public static ReportMonth resolve(String monthParam, String legacyStartDate) {
		return resolve(monthParam, legacyStartDate, new Date());
	}

	public static ReportMonth resolve(String monthParam, String legacyStartDate, Date today) {
		Calendar calendar = Calendar.getInstance();
		if (today != null) {
			calendar.setTime(today);
		}
		String token = monthToken(monthParam);
		if (token == null) {
			token = monthToken(legacyStartDate);
		}
		if (token != null) {
			calendar.set(Calendar.YEAR, Integer.parseInt(token.substring(0, 4)));
			calendar.set(Calendar.MONTH, Integer.parseInt(token.substring(5, 7)) - 1);
		}
		int year = calendar.get(Calendar.YEAR);
		int month = calendar.get(Calendar.MONTH) + 1;
		calendar.set(Calendar.DAY_OF_MONTH, 1);
		calendar.set(Calendar.HOUR_OF_DAY, 0);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		Date start = calendar.getTime();
		calendar.add(Calendar.MONTH, 1);
		calendar.add(Calendar.MILLISECOND, -1);
		Date end = calendar.getTime();
		String value = String.format("%d-%02d", year, month);
		return new ReportMonth(start, end, year, month, value, yearsAround(year, today));
	}

	public Date getStart() {
		return start;
	}

	public Date getEnd() {
		return end;
	}

	public int getYear() {
		return year;
	}

	/** Month of the year, 1 through 12. */
	public int getMonth() {
		return month;
	}

	/** {@code yyyy-MM}. */
	public String getValue() {
		return value;
	}

	public List<Integer> getYears() {
		return years;
	}

	static String monthToken(String raw) {
		if (raw == null) {
			return null;
		}
		String trimmed = raw.trim();
		if (trimmed.length() == 0) {
			return null;
		}
		int comma = trimmed.indexOf(',');
		if (comma >= 0) {
			trimmed = trimmed.substring(0, comma).trim();
		}
		if (trimmed.length() >= 7) {
			String candidate = trimmed.substring(0, 7);
			if (MONTH.matcher(candidate).matches()) {
				return candidate;
			}
		}
		return null;
	}

	private static List<Integer> yearsAround(int selectedYear, Date today) {
		Calendar calendar = Calendar.getInstance();
		if (today != null) {
			calendar.setTime(today);
		}
		int current = calendar.get(Calendar.YEAR);
		int newest = Math.max(current, selectedYear);
		int oldest = Math.min(current - 5, selectedYear);
		List<Integer> years = new ArrayList<Integer>();
		for (int value = newest; value >= oldest; value--) {
			years.add(Integer.valueOf(value));
		}
		return years;
	}
}
