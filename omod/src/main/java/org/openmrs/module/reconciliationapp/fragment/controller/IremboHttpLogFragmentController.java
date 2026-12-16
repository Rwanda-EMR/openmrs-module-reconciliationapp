package org.openmrs.module.reconciliationapp.fragment.controller;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.servlet.http.HttpServletRequest;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.context.Context;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.mohbilling.model.IremboHttpLog;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.ui.framework.SimpleObject;
import org.springframework.web.bind.annotation.RequestParam;

public class IremboHttpLogFragmentController {

	static final int PAGE_SIZE = 25;
	public static final long LIVE_WINDOW_MILLIS = 30L * 60L * 1000L;

	private static final String MINUTE_PATTERN = "yyyy-MM-dd'T'HH:mm";
	private static final String SECOND_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";
	private static final String PICKER_PATTERN = "yyyy-MM-dd HH:mm:ss";
	private static final String PICKER_DISPLAY = "dd MMM yyyy HH:mm";

	public SimpleObject list(UiSessionContext sessionContext, HttpServletRequest request) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requireSystemDeveloper();
		String fromRaw = request.getParameter("from");
		String toRaw = request.getParameter("to");
		boolean live = StringUtils.isBlank(fromRaw) && StringUtils.isBlank(toRaw);
		Date from;
		Date to;
		if (live) {
			to = new Date();
			from = new Date(to.getTime() - LIVE_WINDOW_MILLIS);
		}
		else {
			from = parse(fromRaw);
			to = parse(toRaw);
			if (from == null || to == null || to.before(from)) {
				return SimpleObject.create("rows", new ArrayList<SimpleObject>(), "live", Boolean.FALSE, "error",
						Context.getMessageSourceService().getMessage("reconciliationapp.irembo.invalidRange"));
			}
		}
		List<IremboHttpLog> logs = Context.getService(BillingService.class).listIremboHttpLogs(from, to, PAGE_SIZE);
		List<SimpleObject> rows = new ArrayList<SimpleObject>();
		SimpleDateFormat seconds = new SimpleDateFormat(SECOND_PATTERN);
		if (logs != null) {
			for (IremboHttpLog log : logs) {
				rows.add(SimpleObject.create(
						"id", log.getId(),
						"startedAt", log.getStartedAt() == null ? "" : seconds.format(log.getStartedAt()),
						"method", log.getHttpMethod(),
						"url", log.getUrl(),
						"status", log.getHttpStatus(),
						"durationMs", log.getDurationMs(),
						"errorMessage", log.getErrorMessage()));
			}
		}
		SimpleDateFormat picker = new SimpleDateFormat(PICKER_PATTERN);
		SimpleDateFormat display = new SimpleDateFormat(PICKER_DISPLAY, Context.getLocale());
		return SimpleObject.create("from", picker.format(from), "to", picker.format(to),
				"fromDisplay", display.format(from), "toDisplay", display.format(to), "live", live, "rows", rows);
	}

	public SimpleObject detail(UiSessionContext sessionContext, @RequestParam("id") Long id) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requireSystemDeveloper();
		IremboHttpLog log = Context.getService(BillingService.class).getIremboHttpLog(id);
		if (log == null) {
			return SimpleObject.create("found", Boolean.FALSE);
		}
		SimpleDateFormat seconds = new SimpleDateFormat(SECOND_PATTERN);
		return SimpleObject.create(
				"found", Boolean.TRUE,
				"id", log.getId(),
				"startedAt", log.getStartedAt() == null ? "" : seconds.format(log.getStartedAt()),
				"method", log.getHttpMethod(),
				"url", log.getUrl(),
				"status", log.getHttpStatus(),
				"durationMs", log.getDurationMs(),
				"errorMessage", log.getErrorMessage(),
				"requestBody", log.getRequestBody(),
				"responseBody", log.getResponseBody());
	}

	static Date parse(String raw) {
		if (StringUtils.isBlank(raw)) {
			return null;
		}
		String value = raw.trim();
		String[] patterns = { PICKER_PATTERN, "yyyy-MM-dd HH:mm", MINUTE_PATTERN, SECOND_PATTERN };
		for (String pattern : patterns) {
			try {
				SimpleDateFormat format = new SimpleDateFormat(pattern);
				format.setLenient(false);
				return format.parse(value);
			}
			catch (ParseException ex) {
				// try the next pattern
			}
		}
		return null;
	}
}
