package org.openmrs.module.reconciliationapp.api.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.BillReportUtil;
import org.openmrs.module.mohbilling.businesslogic.ReportsUtil;
import org.openmrs.module.mohbilling.model.BillReportItem;
import org.openmrs.module.mohbilling.model.InsuranceReport;
import org.openmrs.module.mohbilling.model.InsuranceReportGroup;
import org.openmrs.module.mohbilling.model.InsuranceReportItem;
import org.openmrs.module.mohbilling.model.ReconciliationBillSummaryItem;
import org.openmrs.module.mohbilling.model.ReconciliationMismatchDiagnostic;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.reconciliationapp.api.BillSummaryPage;
import org.openmrs.module.reconciliationapp.api.InsuranceScope;
import org.openmrs.module.reconciliationapp.api.ReconciliationService;
import org.openmrs.module.reconciliationapp.api.InsuranceReportPage;
import org.openmrs.module.reconciliationapp.api.ReconciliationReportService;
import org.openmrs.module.reconciliationapp.model.ReconciliationBillSummary;
import org.springframework.transaction.annotation.Transactional;

@Transactional(readOnly = true)
public class ReconciliationReportServiceImpl implements ReconciliationReportService {

	private static final int ID_BATCH_SIZE = 500;

	@Override
	public List<BillReportItem> loadBillReport(Date startDate, Date endDate, String insuranceFilter) {
		requireReportPrivilege();
		Filter filter = parseFilter(insuranceFilter);
		List<BillReportItem> rows = Context.getService(BillingService.class)
				.getBillReportFromEtl(startDate, endDate, filter.insuranceId, filter.insuranceGroupId);
		return rows == null ? new ArrayList<BillReportItem>() : rows;
	}

	@Override
	public List<ReconciliationBillSummary> loadBillSummary(Date startDate, Date endDate, String insuranceFilter) {
		return loadBillSummaryPage(startDate, endDate, insuranceFilter, 1, Integer.MAX_VALUE).getSummaries();
	}

	@Override
	public BillSummaryPage loadBillSummaryPage(Date startDate, Date endDate, String insuranceFilter, int page,
			int pageSize) {
		requireReportPrivilege();
		int safePageSize = pageSize > 0 ? pageSize : DEFAULT_BILL_SUMMARY_PAGE_SIZE;
		int safePage = page > 0 ? page : 1;
		Collection<Integer> allowed = allowedInsuranceIds(insuranceFilter);
		if (allowed != null && allowed.isEmpty()) {
			return new BillSummaryPage(new ArrayList<ReconciliationBillSummary>(), 0, safePage, safePageSize);
		}
		Filter filter = parseFilter(insuranceFilter);
		BillingService billingService = Context.getService(BillingService.class);
		int totalCount = billingService.countReconciliationBillSummaries(startDate, endDate, filter.insuranceId,
				filter.insuranceGroupId, allowed);
		if (totalCount <= 0) {
			return new BillSummaryPage(new ArrayList<ReconciliationBillSummary>(), 0, safePage, safePageSize);
		}
		int totalPages = (int) Math.ceil(totalCount / (double) safePageSize);
		if (safePage > totalPages) {
			safePage = totalPages;
		}
		int firstResult = (safePage - 1) * safePageSize;
		List<ReconciliationBillSummaryItem> rows = billingService.getReconciliationBillSummaries(startDate, endDate,
				filter.insuranceId, filter.insuranceGroupId, firstResult, safePageSize, allowed);
		List<ReconciliationBillSummary> summaries = new ArrayList<ReconciliationBillSummary>();
		if (rows != null) {
			for (ReconciliationBillSummaryItem row : rows) {
				summaries.add(mapSummary(row));
			}
		}
		if (ReconciliationPrivilegeHelper.canRefreshEtl()) {
			explainMismatches(summaries, startDate, endDate);
		}
		return new BillSummaryPage(summaries, totalCount, safePage, safePageSize);
	}

	private void explainMismatches(List<ReconciliationBillSummary> summaries, Date startDate, Date endDate) {
		List<Integer> ids = new ArrayList<Integer>();
		for (ReconciliationBillSummary summary : summaries) {
			if (summary.isAmountsMismatch() && summary.getGlobalBillId() != null) {
				ids.add(summary.getGlobalBillId());
			}
		}
		if (ids.isEmpty()) {
			return;
		}
		Date etlStart = ReconciliationBillingServiceImpl.insuranceEtlStartDate();
		BillingService billingService = Context.getService(BillingService.class);
		Map<Integer, ReconciliationMismatchDiagnostic> byId = new HashMap<Integer, ReconciliationMismatchDiagnostic>();
		for (List<Integer> chunk : chunks(ids)) {
			List<ReconciliationMismatchDiagnostic> diagnostics = billingService
					.getReconciliationMismatchDiagnostics(chunk, startDate, endDate, etlStart);
			if (diagnostics != null) {
				for (ReconciliationMismatchDiagnostic diagnostic : diagnostics) {
					byId.put(diagnostic.getGlobalBillId(), diagnostic);
				}
			}
		}
		for (ReconciliationBillSummary summary : summaries) {
			if (summary.isAmountsMismatch()) {
				summary.setMismatchReasons(
						MismatchExplainer.explain(summary, byId.get(summary.getGlobalBillId()), etlStart));
			}
		}
	}

	@Override
	public InsuranceReport loadInsuranceReport(Date startDate, Date endDate, String insuranceFilter) {
		requireReportPrivilege();
		Filter filter = parseFilter(insuranceFilter);
		return ReportsUtil.getPatientServiceBillReport(
				filter.insuranceId, filter.insuranceGroupId, startDate, endDate);
	}

	@Override
	public InsuranceReportPage loadInsuranceReportPage(Date startDate, Date endDate, String insuranceFilter,
			int page, int pageSize) {
		requireReportPrivilege();
		int safePageSize = pageSize > 0 ? pageSize : DEFAULT_INSURANCE_REPORT_PAGE_SIZE;
		int safePage = page > 0 ? page : 1;
		Collection<Integer> allowed = allowedInsuranceIds(insuranceFilter);
		if (allowed != null && allowed.isEmpty()) {
			return new InsuranceReportPage(null, 0, safePage, safePageSize);
		}
		Filter filter = parseFilter(insuranceFilter);
		BillingService billingService = Context.getService(BillingService.class);
		int totalCount = billingService.countInsuranceReportGlobalBills(filter.insuranceId,
				filter.insuranceGroupId, startDate, endDate, allowed);
		if (totalCount <= 0) {
			return new InsuranceReportPage(null, 0, safePage, safePageSize);
		}
		int totalPages = (int) Math.ceil(totalCount / (double) safePageSize);
		if (safePage > totalPages) {
			safePage = totalPages;
		}
		InsuranceReport report = billingService.getInsuranceReportPageFromEtl(filter.insuranceId,
				filter.insuranceGroupId, startDate, endDate, (safePage - 1) * safePageSize, safePageSize,
				allowed);
		return new InsuranceReportPage(report == null ? null : report.getReportItems(), totalCount, safePage,
				safePageSize);
	}

	@Override
	public Map<Integer, ReconciliationBillSummary> findInsuranceReportMismatches(List<InsuranceReportItem> rows,
			Date startDate, Date endDate) {
		requireReportPrivilege();
		Map<Integer, ReconciliationBillSummary> byId = new LinkedHashMap<Integer, ReconciliationBillSummary>();
		if (rows == null || rows.isEmpty()) {
			return byId;
		}
		for (InsuranceReportItem row : rows) {
			if (row == null || row.getGlobalBillId() == null) {
				continue;
			}
			ReconciliationBillSummary summary = byId.get(row.getGlobalBillId());
			if (summary == null) {
				summary = new ReconciliationBillSummary();
				summary.setGlobalBillId(row.getGlobalBillId());
				summary.setInsuranceTotal100(BigDecimal.ZERO);
				summary.setInsuranceCoPayment(BigDecimal.ZERO);
				summary.setInsuranceRssb(BigDecimal.ZERO);
				byId.put(row.getGlobalBillId(), summary);
			}
			summary.setInsuranceTotal100(summary.getInsuranceTotal100().add(money(row.getTotal100())));
			summary.setInsuranceCoPayment(summary.getInsuranceCoPayment().add(money(row.getTotalPatient())));
			summary.setInsuranceRssb(summary.getInsuranceRssb().add(money(row.getTotalInsurance())));
		}
		BillingService billingService = Context.getService(BillingService.class);
		for (List<Integer> chunk : chunks(new ArrayList<Integer>(byId.keySet()))) {
			List<ReconciliationBillSummaryItem> billTotals = billingService.getBillReportTotalsByGlobalBillIds(chunk,
					startDate, endDate);
			if (billTotals == null) {
				continue;
			}
			for (ReconciliationBillSummaryItem billTotal : billTotals) {
				ReconciliationBillSummary summary = byId.get(billTotal.getGlobalBillId());
				if (summary != null) {
					summary.setBillTotal100(billTotal.getBillTotal100());
					summary.setBillCoPayment(billTotal.getBillCoPayment());
					summary.setBillRssb(billTotal.getBillRssb());
					summary.setInsuranceTotal100(moneyOrZero(billTotal.getInsuranceTotal100()));
					summary.setInsuranceCoPayment(moneyOrZero(billTotal.getInsuranceCoPayment()));
					summary.setInsuranceRssb(moneyOrZero(billTotal.getInsuranceRssb()));
				}
			}
		}
		List<ReconciliationBillSummary> mismatched = new ArrayList<ReconciliationBillSummary>();
		for (Iterator<ReconciliationBillSummary> it = byId.values().iterator(); it.hasNext();) {
			ReconciliationBillSummary summary = it.next();
			if (summary.isAmountsMismatch()) {
				mismatched.add(summary);
			} else {
				it.remove();
			}
		}
		if (ReconciliationPrivilegeHelper.canRefreshEtl()) {
			explainMismatches(mismatched, startDate, endDate);
		}
		return byId;
	}

	@Override
	public ReconciliationBillSummary loadBillSummaryForGlobalBill(Integer globalBillId, Date startDate,
			Date endDate) {
		requireReportPrivilege();
		ReconciliationPrivilegeHelper.requireCanRefreshEtl();
		ReconciliationBillSummaryItem row = Context.getService(BillingService.class)
				.getReconciliationBillSummaryForGlobalBill(globalBillId);
		if (row == null) {
			return null;
		}
		List<ReconciliationBillSummary> summaries = new ArrayList<ReconciliationBillSummary>();
		summaries.add(mapSummary(row));
		explainMismatches(summaries, startDate, endDate);
		return summaries.get(0);
	}

	@Override
	public List<InsuranceReportItem> loadInsuranceReportForGlobalBill(Integer globalBillId) {
		requireReportPrivilege();
		ReconciliationPrivilegeHelper.requireCanRefreshEtl();
		InsuranceReport report = Context.getService(BillingService.class)
				.getInsuranceReportForGlobalBillFromEtl(globalBillId);
		return report == null || report.getReportItems() == null ? new ArrayList<InsuranceReportItem>()
				: report.getReportItems();
	}

	private static BigDecimal money(Double value) {
		return value == null ? BigDecimal.ZERO : BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
	}

	private static BigDecimal moneyOrZero(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	private static List<List<Integer>> chunks(List<Integer> ids) {
		List<List<Integer>> chunks = new ArrayList<List<Integer>>();
		for (int start = 0; start < ids.size(); start += ID_BATCH_SIZE) {
			chunks.add(ids.subList(start, Math.min(ids.size(), start + ID_BATCH_SIZE)));
		}
		return chunks;
	}

	private ReconciliationBillSummary mapSummary(ReconciliationBillSummaryItem row) {
		ReconciliationBillSummary summary = new ReconciliationBillSummary();
		if (row == null) {
			return summary;
		}
		summary.setGlobalBillId(row.getGlobalBillId());
		summary.setAdmissionId(row.getAdmissionId());
		summary.setVoucherId(row.getVoucherId());
		summary.setPatientIdentifier(row.getPatientIdentifier());
		summary.setPatientNames(row.getPatientNames());
		summary.setPatientNid(row.getPatientNid());
		summary.setInsuranceName(row.getInsuranceName());
		summary.setAdmissionDate(row.getAdmissionDate());
		summary.setDischargeDate(row.getDischargeDate());
		summary.setItemCount(row.getItemCount());
		summary.setBillTotal100(row.getBillTotal100());
		summary.setBillCoPayment(row.getBillCoPayment());
		summary.setBillRssb(row.getBillRssb());
		summary.setInsuranceTotal100(row.getInsuranceTotal100());
		summary.setInsuranceCoPayment(row.getInsuranceCoPayment());
		summary.setInsuranceRssb(row.getInsuranceRssb());
		summary.setRecoveryLocked(Boolean.TRUE.equals(row.getRecoveryLocked()));
		return summary;
	}

	private void requireReportPrivilege() {
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_REPORTS);
	}

	/**
	 * Null when the user is unrestricted. Empty when a restricted Checker has no assignments or
	 * asked for a filter outside their scope, so the caller returns an empty page without SQL.
	 */
	private Collection<Integer> allowedInsuranceIds(String insuranceFilter) {
		InsuranceScope scope = Context.getService(ReconciliationService.class).getCurrentInsuranceScope();
		if (!scope.isRestricted()) {
			return null;
		}
		if (scope.getAllowedInsuranceIds().isEmpty() || !scope.allowsFilter(insuranceFilter)) {
			return java.util.Collections.emptyList();
		}
		return scope.getAllowedInsuranceIds();
	}

	/**
	 * Unknown or retired groups match nothing (group id -1) instead of falling back to every insurer.
	 */
	private Filter parseFilter(String value) {
		Filter filter = new Filter();
		String normalized = StringUtils.trimToNull(value);
		if (normalized == null) {
			return filter;
		}
		if (normalized.toLowerCase().startsWith("category:")) {
			normalized = BillReportUtil.normalizeInsuranceFilterValue(normalized);
			if (normalized == null) {
				filter.insuranceGroupId = NO_GROUP;
				return filter;
			}
		}
		if (normalized.toLowerCase().startsWith(BillReportUtil.FILTER_PREFIX_GROUP)) {
			Integer groupId = parseInt(normalized.substring(BillReportUtil.FILTER_PREFIX_GROUP.length()));
			InsuranceReportGroup group = groupId == null ? null
					: Context.getService(BillingService.class).getInsuranceReportGroup(groupId);
			filter.insuranceGroupId = group != null && !group.isVoided() ? groupId : NO_GROUP;
			return filter;
		}
		if (normalized.toLowerCase().startsWith("id:")) {
			normalized = normalized.substring("id:".length()).trim();
		}
		filter.insuranceId = parseInt(normalized);
		if (filter.insuranceId == null) {
			InsuranceReportGroup group = Context.getService(BillingService.class)
					.getInsuranceReportGroupByName(normalized);
			filter.insuranceGroupId = group != null ? group.getId() : NO_GROUP;
		}
		return filter;
	}

	private static Integer parseInt(String value) {
		try {
			return Integer.valueOf(value.trim());
		}
		catch (NumberFormatException ex) {
			return null;
		}
	}

	private static final Integer NO_GROUP = -1;

	private static class Filter {
		private Integer insuranceId;
		private Integer insuranceGroupId;
	}
}
