package org.openmrs.module.reconciliationapp.fragment.controller;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.openmrs.api.context.Context;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.mohbilling.businesslogic.IremboHttpSeries;
import org.openmrs.module.mohbilling.model.IremboHttpMinute;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.IremboChartRefresh;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.ui.framework.SimpleObject;
import org.springframework.web.bind.annotation.RequestParam;

public class IremboChartFragmentController {

	public SimpleObject minutes(UiSessionContext sessionContext) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requireSystemDeveloper();
		Date now = new Date();
		Date[] window = IremboHttpSeries.lastMinutes(now, 30);
		Date from = window[0];
		Date to = now;
		List<IremboHttpMinute> minutes = Context.getService(BillingService.class).getIremboHttpMinutes(from, to);
		List<String> labels = new ArrayList<String>();
		List<Integer> counts = new ArrayList<Integer>();
		List<Integer> averages = new ArrayList<Integer>();
		SimpleDateFormat label = new SimpleDateFormat("HH:mm");
		if (minutes != null) {
			for (IremboHttpMinute minute : minutes) {
				labels.add(minute.getMinute() == null ? "" : label.format(minute.getMinute()));
				counts.add(minute.getRequestCount());
				Integer average = minute.getAverageDurationMs();
				averages.add(minute.getRequestCount() > 0 && average != null ? average : Integer.valueOf(0));
			}
		}
		return SimpleObject.create("labels", labels, "counts", counts, "avgDurationMs", averages, "refreshSeconds",
				IremboChartRefresh.current());
	}

	public SimpleObject saveRefresh(UiSessionContext sessionContext, @RequestParam("seconds") String seconds) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requireSystemDeveloper();
		int saved = IremboChartRefresh.save(seconds);
		return SimpleObject.create("refreshSeconds", saved);
	}
}
