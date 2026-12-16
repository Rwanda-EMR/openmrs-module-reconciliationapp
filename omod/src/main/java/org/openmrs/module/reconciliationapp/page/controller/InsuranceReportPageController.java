package org.openmrs.module.reconciliationapp.page.controller;

import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.context.Context;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.mohbilling.model.InsuranceReportItem;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReportMonth;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.reconciliationapp.api.InsuranceReportPage;
import org.openmrs.module.reconciliationapp.api.InsuranceScope;
import org.openmrs.module.reconciliationapp.api.ReconciliationBillingService;
import org.openmrs.module.reconciliationapp.api.ReconciliationReportService;
import org.openmrs.module.reconciliationapp.api.ReconciliationService;
import org.openmrs.module.reconciliationapp.model.ReconciliationBillSummary;
import org.openmrs.module.reconciliationapp.page.controller.ReconciliationPageSupport.VoucherSearch;
import org.openmrs.module.uicommons.util.InfoErrorMessageUtil;
import org.openmrs.ui.framework.UiUtils;
import org.openmrs.ui.framework.page.PageModel;
import org.springframework.web.bind.annotation.RequestParam;

public class InsuranceReportPageController {

	public void get(UiSessionContext sessionContext, PageModel model,
			@RequestParam(value = "month", required = false) String monthParam,
			@RequestParam(value = "startDate", required = false) String startDateParam,
			@RequestParam(value = "insuranceFilter", required = false) String insuranceFilter,
			@RequestParam(value = "page", required = false) String pageParam,
			@RequestParam(value = "voucher", required = false) String voucherParam) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_REPORTS);
		ReportMonth reportMonth = ReconciliationPageSupport.reportMonth(monthParam, startDateParam);
		Date startDate = reportMonth.getStart();
		Date endDate = reportMonth.getEnd();
		String cleanInsurance = ReconciliationPageSupport.insuranceFilter(insuranceFilter);
		Integer page = ReconciliationPageSupport.parsePage(pageParam);
		ReconciliationReportService reportService = Context.getService(ReconciliationReportService.class);
		VoucherSearch voucherSearch = ReconciliationPageSupport.voucherSearch(voucherParam);
		InsuranceReportPage reportPage = null;
		if (voucherSearch != null && voucherSearch.getGlobalBillId() != null) {
			List<InsuranceReportItem> voucherRows = reportService
					.loadInsuranceReportForGlobalBill(voucherSearch.getGlobalBillId());
			if (voucherRows.isEmpty()) {
				voucherSearch.noRows();
			}
			else {
				reportPage = new InsuranceReportPage(voucherRows, 1, 1,
						ReconciliationReportService.DEFAULT_INSURANCE_REPORT_PAGE_SIZE);
			}
		}
		if (reportPage == null) {
			reportPage = reportService.loadInsuranceReportPage(startDate, endDate, cleanInsurance,
					page == null ? 1 : page, ReconciliationReportService.DEFAULT_INSURANCE_REPORT_PAGE_SIZE);
		}
		model.addAttribute("voucher", voucherSearch == null ? "" : voucherSearch.getVoucher());
		model.addAttribute("voucherFound", voucherSearch != null && voucherSearch.getGlobalBillId() != null);
		model.addAttribute("voucherMessage", voucherSearch == null ? null : voucherSearch.getMessage());
		List<InsuranceReportItem> rows = reportPage.getRows();
		Map<Integer, ReconciliationBillSummary> mismatches = rows.isEmpty()
				? Collections.<Integer, ReconciliationBillSummary> emptyMap()
				: reportService.findInsuranceReportMismatches(rows, startDate, endDate);
		model.addAttribute("rows", rows);
		model.addAttribute("page", reportPage.getPage());
		model.addAttribute("totalCount", reportPage.getTotalCount());
		model.addAttribute("totalPages", reportPage.getTotalPages());
		model.addAttribute("fromIndex", reportPage.getFromIndex());
		model.addAttribute("toIndex", reportPage.getToIndex());
		model.addAttribute("mismatches", mismatches);
		model.addAttribute("startDate", startDate);
		model.addAttribute("endDate", endDate);
		model.addAttribute("reportMonth", reportMonth.getValue());
		model.addAttribute("reportYear", Integer.valueOf(reportMonth.getYear()));
		model.addAttribute("reportMonthNumber", Integer.valueOf(reportMonth.getMonth()));
		model.addAttribute("reportYears", reportMonth.getYears());
		model.addAttribute("startDateValue", ReconciliationPageSupport.format(startDate));
		model.addAttribute("endDateValue", ReconciliationPageSupport.format(endDate));
		model.addAttribute("insuranceFilter", cleanInsurance == null ? "" : cleanInsurance);
		InsuranceScope scope = Context.getService(ReconciliationService.class).getCurrentInsuranceScope();
		model.addAttribute("insuranceOptions", ReconciliationPageSupport.insuranceOptions(scope));
		model.addAttribute("noAssignedInsurances",
				scope.isRestricted() && scope.getAllowedInsuranceIds().isEmpty());
		boolean checkerWaitsForLock = ReconciliationPrivilegeHelper.checkerWaitsForLock();
		model.addAttribute("canRefreshEtl", ReconciliationPrivilegeHelper.canRefreshEtl());
		model.addAttribute("checkerWaitsForLock", checkerWaitsForLock);
		model.addAttribute("lockedGlobalBillIds", lockedGlobalBillIds(rows, checkerWaitsForLock));
	}

	private Set<Integer> lockedGlobalBillIds(List<InsuranceReportItem> rows, boolean checkerWaitsForLock) {
		if (!checkerWaitsForLock || rows == null || rows.isEmpty()) {
			return Collections.emptySet();
		}
		Set<Integer> ids = new LinkedHashSet<Integer>();
		for (InsuranceReportItem row : rows) {
			if (row != null && row.getGlobalBillId() != null) {
				ids.add(row.getGlobalBillId());
			}
		}
		if (ids.isEmpty()) {
			return Collections.emptySet();
		}
		Set<Integer> locked = Context.getService(BillingService.class).getRecoveryLockedGlobalBillIds(ids);
		return locked == null ? Collections.<Integer>emptySet() : locked;
	}

	public String post(UiSessionContext sessionContext, UiUtils ui,
			@RequestParam(value = "refreshGlobalBillId", required = false) String refreshGlobalBillId,
			@RequestParam(value = "month", required = false) String month,
			@RequestParam(value = "startDate", required = false) String startDate,
			@RequestParam(value = "insuranceFilter", required = false) String insuranceFilter,
			@RequestParam(value = "page", required = false) String page,
			@RequestParam(value = "voucher", required = false) String voucher) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_REPORTS);
		try {
			String globalBillId = ReconciliationPageSupport.firstValue(refreshGlobalBillId);
			if (StringUtils.isNotBlank(globalBillId)) {
				Context.getService(ReconciliationBillingService.class)
						.refreshGlobalBillEtl(Integer.valueOf(globalBillId.trim()));
				InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(),
						Context.getMessageSourceService().getMessage("reconciliationapp.billReport.refreshDone"));
			}
		}
		catch (Exception ex) {
			InfoErrorMessageUtil.flashErrorMessage(sessionContext.getSession(),
					StringUtils.isNotBlank(ex.getMessage()) ? ex.getMessage() : "Unable to refresh the selected voucher.");
		}
		Map<String, Object> parameters = new LinkedHashMap<String, Object>();
		parameters.put("month", ReconciliationPageSupport.reportMonth(month, startDate).getValue());
		String cleanInsurance = ReconciliationPageSupport.firstValue(insuranceFilter);
		if (StringUtils.isNotBlank(cleanInsurance)) {
			parameters.put("insuranceFilter", cleanInsurance);
		}
		String cleanPage = ReconciliationPageSupport.firstValue(page);
		if (StringUtils.isNotBlank(cleanPage)) {
			parameters.put("page", cleanPage);
		}
		String cleanVoucher = ReconciliationPageSupport.firstValue(voucher);
		if (cleanVoucher != null && ReconciliationPrivilegeHelper.canRefreshEtl()) {
			parameters.put("voucher", cleanVoucher);
		}
		return "redirect:" + ui.pageLinkWithoutContextPath("reconciliationapp", "insuranceReport", parameters);
	}
}
