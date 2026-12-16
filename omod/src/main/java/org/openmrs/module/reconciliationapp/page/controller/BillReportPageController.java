package org.openmrs.module.reconciliationapp.page.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.context.Context;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.reconciliationapp.ReportMonth;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.reconciliationapp.api.BillLockResult;
import org.openmrs.module.reconciliationapp.api.BillSummaryPage;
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

public class BillReportPageController {

	public void get(UiSessionContext sessionContext, PageModel model,
			@RequestParam(value = "month", required = false) String monthParam,
			@RequestParam(value = "startDate", required = false) String startDateParam,
			@RequestParam(value = "insuranceFilter", required = false) String insuranceFilter,
			@RequestParam(value = "page", required = false) String pageParam,
			@RequestParam(value = "voucher", required = false) String voucherParam) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_REPORTS);
		ReportMonth reportMonth = ReconciliationPageSupport.reportMonth(monthParam, startDateParam);
		java.util.Date startDate = reportMonth.getStart();
		java.util.Date endDate = reportMonth.getEnd();
		String cleanInsurance = ReconciliationPageSupport.insuranceFilter(insuranceFilter);
		Integer page = ReconciliationPageSupport.parsePage(pageParam);
		int requestedPage = page == null ? 1 : page;
		ReconciliationReportService reportService = Context.getService(ReconciliationReportService.class);
		VoucherSearch voucherSearch = ReconciliationPageSupport.voucherSearch(voucherParam);
		BillSummaryPage summaryPage = null;
		if (voucherSearch != null && voucherSearch.getGlobalBillId() != null) {
			ReconciliationBillSummary summary = reportService.loadBillSummaryForGlobalBill(
					voucherSearch.getGlobalBillId(), startDate, endDate);
			if (summary == null) {
				voucherSearch.noRows();
			}
			else {
				summaryPage = new BillSummaryPage(Collections.singletonList(summary), 1, 1,
						ReconciliationReportService.DEFAULT_BILL_SUMMARY_PAGE_SIZE);
			}
		}
		if (summaryPage == null) {
			summaryPage = reportService.loadBillSummaryPage(startDate, endDate, cleanInsurance, requestedPage,
					ReconciliationReportService.DEFAULT_BILL_SUMMARY_PAGE_SIZE);
		}
		model.addAttribute("voucher", voucherSearch == null ? "" : voucherSearch.getVoucher());
		model.addAttribute("voucherFound", voucherSearch != null && voucherSearch.getGlobalBillId() != null);
		model.addAttribute("voucherMessage", voucherSearch == null ? null : voucherSearch.getMessage());
		model.addAttribute("summaries", summaryPage.getSummaries());
		model.addAttribute("page", summaryPage.getPage());
		model.addAttribute("pageSize", summaryPage.getPageSize());
		model.addAttribute("totalCount", summaryPage.getTotalCount());
		model.addAttribute("totalPages", summaryPage.getTotalPages());
		model.addAttribute("fromIndex", summaryPage.getFromIndex());
		model.addAttribute("toIndex", summaryPage.getToIndex());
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
		model.addAttribute("canLockBills", ReconciliationPrivilegeHelper.canLockBills());
		model.addAttribute("canRefreshEtl", ReconciliationPrivilegeHelper.canRefreshEtl());
		model.addAttribute("checkerWaitsForLock", ReconciliationPrivilegeHelper.checkerWaitsForLock());
	}

	public String post(UiSessionContext sessionContext, UiUtils ui,
			@RequestParam(value = "globalBillId", required = false) String[] globalBillId,
			@RequestParam(value = "singleGlobalBillId", required = false) String singleGlobalBillId,
			@RequestParam(value = "refreshGlobalBillId", required = false) String refreshGlobalBillId,
			@RequestParam(value = "reason", required = false) String reason,
			@RequestParam(value = "month", required = false) String month,
			@RequestParam(value = "startDate", required = false) String startDate,
			@RequestParam(value = "insuranceFilter", required = false) String insuranceFilter,
			@RequestParam(value = "page", required = false) String page,
			@RequestParam(value = "voucher", required = false) String voucher) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_REPORTS);
		try {
			if (StringUtils.isNotBlank(refreshGlobalBillId)) {
				Context.getService(ReconciliationBillingService.class)
						.refreshGlobalBillEtl(Integer.valueOf(refreshGlobalBillId.trim()));
				InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(),
						Context.getMessageSourceService().getMessage("reconciliationapp.billReport.refreshDone"));
			}
			else {
				List<Integer> billIds = new ArrayList<Integer>();
				if (StringUtils.isNotBlank(singleGlobalBillId)) {
					billIds.add(Integer.valueOf(singleGlobalBillId.trim()));
				}
				else if (globalBillId != null) {
					for (String value : globalBillId) {
						if (StringUtils.isNotBlank(value)) {
							billIds.add(Integer.valueOf(value.trim()));
						}
					}
				}
				BillLockResult result = Context.getService(ReconciliationBillingService.class)
						.lockReportBills(billIds, reason);
				String message = Context.getMessageSourceService()
						.getMessage("reconciliationapp.billReport.lockedCount")
						.replace("{0}", String.valueOf(result.getLocked()));
				if (result.getSkipped() > 0) {
					message = message + " " + Context.getMessageSourceService()
							.getMessage("reconciliationapp.billReport.skippedCount")
							.replace("{0}", String.valueOf(result.getSkipped()));
				}
				if (StringUtils.isNotBlank(result.getFailure())) {
					message = message + " " + result.getFailure();
				}
				InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(), message);
			}
		}
		catch (Exception ex) {
			InfoErrorMessageUtil.flashErrorMessage(sessionContext.getSession(),
					StringUtils.isNotBlank(ex.getMessage()) ? ex.getMessage() : "Unable to update the selected bills.");
		}
		Map<String, Object> parameters = new LinkedHashMap<String, Object>();
		parameters.put("month", ReconciliationPageSupport.reportMonth(month, startDate).getValue());
		String cleanInsurance = ReconciliationPageSupport.firstValue(insuranceFilter);
		String cleanPage = ReconciliationPageSupport.firstValue(page);
		if (StringUtils.isNotBlank(cleanInsurance)) {
			parameters.put("insuranceFilter", cleanInsurance);
		}
		if (StringUtils.isNotBlank(cleanPage)) {
			parameters.put("page", cleanPage);
		}
		String cleanVoucher = ReconciliationPageSupport.firstValue(voucher);
		if (cleanVoucher != null && ReconciliationPrivilegeHelper.canRefreshEtl()) {
			parameters.put("voucher", cleanVoucher);
		}
		return "redirect:" + ui.pageLinkWithoutContextPath("reconciliationapp", "billReport", parameters);
	}
}
