package org.openmrs.module.reconciliationapp;

import java.util.Calendar;
import java.util.Date;

import org.junit.Assert;
import org.junit.Test;

public class ReportMonthTest {

	@Test
	public void resolve_usesTheFirstAndLastDayOfTheNamedMonth() {
		ReportMonth december = ReportMonth.resolve("2026-12", null, today());

		Assert.assertEquals("2026-12", december.getValue());
		Assert.assertEquals(2026, december.getYear());
		Assert.assertEquals(12, december.getMonth());
		assertDay(december.getStart(), 2026, Calendar.DECEMBER, 1, 0, 0, 0, 0);
		assertDay(december.getEnd(), 2026, Calendar.DECEMBER, 31, 23, 59, 59, 999);
	}

	@Test
	public void resolve_readsTheMonthFromALegacyStartDateAndFromADuplicatedParameter() {
		ReportMonth fromDay = ReportMonth.resolve(null, "2026-02-15", today());
		ReportMonth fromDuplicate = ReportMonth.resolve("2024-02,2024-02", null, today());

		Assert.assertEquals("2026-02", fromDay.getValue());
		assertDay(fromDay.getEnd(), 2026, Calendar.FEBRUARY, 28, 23, 59, 59, 999);
		Assert.assertEquals("2024-02", fromDuplicate.getValue());
		assertDay(fromDuplicate.getEnd(), 2024, Calendar.FEBRUARY, 29, 23, 59, 59, 999);
	}

	@Test
	public void resolve_defaultsToTheCurrentMonth() {
		ReportMonth current = ReportMonth.resolve("2026-13", "soon", today());

		Assert.assertEquals("2026-12", current.getValue());
		Assert.assertEquals(Integer.valueOf(2026), current.getYears().get(0));
		Assert.assertEquals(Integer.valueOf(2021), current.getYears().get(current.getYears().size() - 1));
	}

	private static void assertDay(Date value, int year, int month, int day, int hour, int minute, int second,
			int millis) {
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(value);
		Assert.assertEquals(year, calendar.get(Calendar.YEAR));
		Assert.assertEquals(month, calendar.get(Calendar.MONTH));
		Assert.assertEquals(day, calendar.get(Calendar.DAY_OF_MONTH));
		Assert.assertEquals(hour, calendar.get(Calendar.HOUR_OF_DAY));
		Assert.assertEquals(minute, calendar.get(Calendar.MINUTE));
		Assert.assertEquals(second, calendar.get(Calendar.SECOND));
		Assert.assertEquals(millis, calendar.get(Calendar.MILLISECOND));
	}

	private static Date today() {
		Calendar calendar = Calendar.getInstance();
		calendar.set(2026, Calendar.DECEMBER, 8, 14, 46, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		return calendar.getTime();
	}
}
