package org.openmrs.module.reconciliationapp.page.controller;

import java.util.Date;

import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.ui.framework.page.PageModel;

public class IremboHttpPageController {

	public void get(UiSessionContext sessionContext, PageModel model) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requireSystemDeveloper();
		Date to = new Date();
		Date from = new Date(to.getTime() - 30L * 60L * 1000L);
		model.addAttribute("fromDate", from);
		model.addAttribute("toDate", to);
	}
}
