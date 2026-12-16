package org.openmrs.module.reconciliationapp.page.controller;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.BillReportUtil;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.reconciliationapp.ReportMonth;
import org.openmrs.module.reconciliationapp.api.InsuranceScope;

final class ReconciliationPageSupport {

	private static final String PATTERN = "yyyy-MM-dd";

	private ReconciliationPageSupport() {
	}

	static ReportMonth reportMonth(String monthParam, String legacyStartDate) {
		return ReportMonth.resolve(firstValue(monthParam), firstValue(legacyStartDate));
	}

	static Date parseStart(String value) {
		Date parsed = parse(value);
		if (parsed != null) {
			return startOfDay(parsed);
		}
		return startOfDay(new Date());
	}

	static Date parseEnd(String value) {
		Date parsed = parse(value);
		return endOfDay(parsed == null ? new Date() : parsed);
	}

	/** First value of the insurance filter, with legacy {@code category:NAME} links turned into {@code group:ID}. */
	static String insuranceFilter(String value) {
		String first = firstValue(value);
		String normalized = BillReportUtil.normalizeInsuranceFilterValue(first);
		return normalized != null ? normalized : first;
	}

	/** One option per Recovery insurance group, other insurers individually. */
	static List<Map<String, String>> insuranceOptions(InsuranceScope scope) {
		List<Map<String, String>> options = BillReportUtil.buildInsuranceFilterOptions();
		if (scope == null || !scope.isRestricted()) {
			return options;
		}
		List<Map<String, String>> visible = new ArrayList<Map<String, String>>();
		for (Map<String, String> option : options) {
			if (scope.allowsFilter(option.get("value"))) {
				visible.add(option);
			}
		}
		return visible;
	}

	/**
	 * Recovery-only voucher lookup by {@code GlobalBill.billIdentifier}. Null when no voucher was asked for.
	 * Callers that fill the table from the voucher call {@link VoucherSearch#noRows()} when it has no ETL rows.
	 */
	static VoucherSearch voucherSearch(String voucherParam) {
		String voucher = firstValue(voucherParam);
		if (voucher == null) {
			return null;
		}
		ReconciliationPrivilegeHelper.requireCanRefreshEtl();
		VoucherSearch search = new VoucherSearch(voucher);
		try {
			GlobalBill globalBill = Context.getService(BillingService.class).getGlobalBillByBillIdentifier(voucher);
			if (globalBill == null || globalBill.getGlobalBillId() == null) {
				search.messageCode = "reconciliationapp.voucherSearch.notFound";
			}
			else {
				search.globalBillId = globalBill.getGlobalBillId();
			}
		}
		catch (RuntimeException ex) {
			String type = ex.getClass().getSimpleName();
			if (!type.contains("NonUniqueResult") && !type.contains("IncorrectResultSize")) {
				throw ex;
			}
			search.messageCode = "reconciliationapp.voucherSearch.several";
		}
		return search;
	}

	static final class VoucherSearch {

		private final String voucher;
		private Integer globalBillId;
		private String messageCode;

		private VoucherSearch(String voucher) {
			this.voucher = voucher;
		}

		void noRows() {
			globalBillId = null;
			messageCode = "reconciliationapp.voucherSearch.noRows";
		}

		String getVoucher() {
			return voucher;
		}

		Integer getGlobalBillId() {
			return globalBillId;
		}

		String getMessage() {
			return messageCode == null ? null
					: Context.getMessageSourceService().getMessage(messageCode).replace("{0}", voucher);
		}
	}

	static String format(Date value) {
		return new SimpleDateFormat(PATTERN).format(value);
	}

	/**
	 * Takes the first value when the UI framework duplicates query params into a
	 * comma-separated string (e.g. {@code 2026-07-01,2026-07-01}).
	 */
	static String firstValue(String value) {
		if (StringUtils.isBlank(value)) {
			return null;
		}
		String trimmed = value.trim();
		int comma = trimmed.indexOf(',');
		return comma < 0 ? trimmed : trimmed.substring(0, comma).trim();
	}

	static Integer parsePage(String value) {
		String first = firstValue(value);
		if (first == null) {
			return null;
		}
		try {
			int page = Integer.parseInt(first);
			return page > 0 ? page : 1;
		}
		catch (NumberFormatException ex) {
			return null;
		}
	}

	private static Date parse(String value) {
		String first = firstValue(value);
		if (first == null) {
			return null;
		}
		try {
			SimpleDateFormat format = new SimpleDateFormat(PATTERN);
			format.setLenient(false);
			return format.parse(first);
		}
		catch (ParseException ex) {
			return null;
		}
	}

	private static Date startOfDay(Date value) {
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(value);
		calendar.set(Calendar.HOUR_OF_DAY, 0);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		return calendar.getTime();
	}

	private static Date endOfDay(Date value) {
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(value);
		calendar.set(Calendar.HOUR_OF_DAY, 23);
		calendar.set(Calendar.MINUTE, 59);
		calendar.set(Calendar.SECOND, 59);
		calendar.set(Calendar.MILLISECOND, 999);
		return calendar.getTime();
	}
}
