package org.openmrs.module.reconciliationapp.page.controller;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.ui.framework.UiUtils;
import org.openmrs.ui.framework.page.PageModel;

public class DashboardPageController {

	public String get(UiSessionContext sessionContext, PageModel model, UiUtils ui) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_DASHBOARD);
		if (ReconciliationPrivilegeHelper.checkerWaitsForLock()) {
			return "redirect:" + ui.pageLinkWithoutContextPath("reconciliationapp", "billReport",
					Collections.<String, Object>emptyMap());
		}
		Calendar calendar = Calendar.getInstance();
		int year = calendar.get(Calendar.YEAR);
		int month = calendar.get(Calendar.MONTH) + 1;
		List<Integer> years = new ArrayList<Integer>();
		for (int value = year; value >= year - 5; value--) {
			years.add(value);
		}
		model.addAttribute("chartYear", year);
		model.addAttribute("chartMonth", month < 10 ? "0" + month : String.valueOf(month));
		model.addAttribute("chartYears", years);
		model.addAttribute("showIremboChart", ReconciliationPrivilegeHelper.isSystemDeveloper());
		return null;
	}
}
