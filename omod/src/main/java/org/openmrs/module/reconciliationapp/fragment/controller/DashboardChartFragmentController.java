package org.openmrs.module.reconciliationapp.fragment.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

import javax.servlet.http.HttpServletRequest;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.APIAuthenticationException;
import org.openmrs.api.context.Context;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.mohbilling.model.DashboardInsuranceTotal;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.ui.framework.SimpleObject;

public class DashboardChartFragmentController {

	private static final Pattern MONTH = Pattern.compile("\\d{4}-(0[1-9]|1[0-2])");

	public SimpleObject totals(UiSessionContext sessionContext, HttpServletRequest request) {
		String month = request.getParameter("month");
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_DASHBOARD);
		if (ReconciliationPrivilegeHelper.checkerWaitsForLock()) {
			throw new APIAuthenticationException("The dashboard chart is not available for checkers.");
		}
		Date[] range = monthRange(month);
		List<DashboardInsuranceTotal> rows = Context.getService(BillingService.class)
				.getDashboardInsuranceTotals(range[0], range[1]);
		List<String> labels = new ArrayList<String>();
		List<Double> billTotals = new ArrayList<Double>();
		List<Double> insuranceTotals = new ArrayList<Double>();
		String none = Context.getMessageSourceService().getMessage("reconciliationapp.dashboard.none");
		if (rows != null) {
			for (DashboardInsuranceTotal row : rows) {
				labels.add(label(row, none));
				billTotals.add(amount(row.getBillTotal100()));
				insuranceTotals.add(amount(row.getInsuranceTotal100()));
			}
		}
		return SimpleObject.create("labels", labels, "billTotals", billTotals, "insuranceTotals", insuranceTotals);
	}

	private static String label(DashboardInsuranceTotal row, String none) {
		if (StringUtils.isNotBlank(row.getInsuranceName())) {
			return row.getInsuranceName();
		}
		if (row.getInsuranceId() == null) {
			return StringUtils.isBlank(none) ? "None" : none;
		}
		return "Insurance #" + row.getInsuranceId();
	}

	private static double amount(BigDecimal value) {
		return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP).doubleValue();
	}

	private static Date[] monthRange(String month) {
		Calendar calendar = Calendar.getInstance();
		String value = month == null ? "" : month.trim();
		if (MONTH.matcher(value).matches()) {
			calendar.set(Calendar.YEAR, Integer.parseInt(value.substring(0, 4)));
			calendar.set(Calendar.MONTH, Integer.parseInt(value.substring(5, 7)) - 1);
		}
		calendar.set(Calendar.DAY_OF_MONTH, 1);
		calendar.set(Calendar.HOUR_OF_DAY, 0);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		Date start = calendar.getTime();
		calendar.add(Calendar.MONTH, 1);
		calendar.add(Calendar.MILLISECOND, -1);
		return new Date[] { start, calendar.getTime() };
	}
}
