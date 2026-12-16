package org.openmrs.module.reconciliationapp.page.controller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.APIAuthenticationException;
import org.openmrs.api.context.Context;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.mohbilling.businesslogic.GlobalBillUtil;
import org.openmrs.module.mohbilling.model.BillReportItem;
import org.openmrs.module.mohbilling.model.Consommation;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.model.PatientServiceBill;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationAppConstants;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.reconciliationapp.api.InsuranceCategoryServiceIds;
import org.openmrs.module.reconciliationapp.api.InsuranceScope;
import org.openmrs.module.reconciliationapp.api.ReconciliationBillingService;
import org.openmrs.module.reconciliationapp.api.ReconciliationService;
import org.openmrs.module.reconciliationapp.model.ReconciliationItemAdjustment;
import org.openmrs.module.uicommons.util.InfoErrorMessageUtil;
import org.openmrs.ui.framework.UiUtils;
import org.openmrs.ui.framework.page.PageModel;
import org.springframework.web.bind.annotation.RequestParam;

public class GlobalBillPageController {

	public void get(UiSessionContext sessionContext, PageModel model,
			@RequestParam("globalBillId") Integer globalBillId,
			@RequestParam(value = "reportStartDate", required = false) String reportStartDate,
			@RequestParam(value = "reportEndDate", required = false) String reportEndDate,
			@RequestParam(value = "reportInsuranceFilter", required = false) String reportInsuranceFilter,
			@RequestParam(value = "reportPage", required = false) String reportPage,
			@RequestParam(value = "startDate", required = false) String legacyStartDate,
			@RequestParam(value = "endDate", required = false) String legacyEndDate,
			@RequestParam(value = "insuranceFilter", required = false) String legacyInsuranceFilter,
			@RequestParam(value = "page", required = false) String legacyPage) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_GLOBAL_BILL);
		GlobalBill globalBill = GlobalBillUtil.getGlobalBill(globalBillId);
		if (globalBill == null) {
			throw new IllegalArgumentException("Global bill not found: " + globalBillId);
		}
		requireInsuranceInScope(globalBill);
		requireCheckerBillLocked(globalBill);
		ReconciliationService service = Context.getService(ReconciliationService.class);
		List<PatientServiceBill> items = billItems(globalBill);
		InsuranceCategoryServiceIds categoryIds = Context.getService(ReconciliationBillingService.class)
				.insuranceCategoryServiceIds();
		Map<Integer, ReconciliationItemAdjustment> adjustments =
				new LinkedHashMap<Integer, ReconciliationItemAdjustment>();
		for (ReconciliationItemAdjustment adjustment : service.getAdjustments(globalBillId)) {
			adjustments.put(adjustment.getPatientServiceBillId(), adjustment);
		}
		BillReportItem billHeader = Context.getService(BillingService.class)
				.getBillReportHeaderFromEtl(globalBillId);
		boolean canRefreshEtl = ReconciliationPrivilegeHelper.canRefreshEtl();
		model.addAttribute("globalBill", globalBill);
		model.addAttribute("items", items);
		model.addAttribute("billItemRows", BillItemClassifier.rows(items, categoryIds, globalBill));
		model.addAttribute("adjustmentsByItem", adjustments);
		model.addAttribute("billHeader", billHeader);
		model.addAttribute("headerIncomplete", isHeaderIncomplete(billHeader));
		model.addAttribute("canLock", ReconciliationPrivilegeHelper.canLockBills());
		model.addAttribute("canMark", ReconciliationPrivilegeHelper.canMarkItems());
		model.addAttribute("canUnlock",
				ReconciliationPrivilegeHelper.hasPrivilege(ReconciliationAppActivator.PRIVILEGE_UNLOCK));
		model.addAttribute("canRefreshEtl", canRefreshEtl);
		addReturnParams(model,
				firstNonBlank(reportStartDate, legacyStartDate),
				firstNonBlank(reportEndDate, legacyEndDate),
				firstNonBlank(reportInsuranceFilter, legacyInsuranceFilter),
				firstNonBlank(reportPage, legacyPage));
	}

	public String post(UiSessionContext sessionContext, UiUtils ui,
			@RequestParam("globalBillId") Integer globalBillId,
			@RequestParam("action") String action,
			@RequestParam(value = "reason", required = false) String reason,
			@RequestParam(value = "comment", required = false) String comment,
			@RequestParam(value = "patientServiceBillId", required = false) Integer patientServiceBillId,
			@RequestParam(value = "status", required = false) String status,
			@RequestParam(value = "adjustedAmount", required = false) String adjustedAmount,
			@RequestParam(value = "adjustmentId", required = false) Integer adjustmentId,
			@RequestParam(value = "reportStartDate", required = false) String reportStartDate,
			@RequestParam(value = "reportEndDate", required = false) String reportEndDate,
			@RequestParam(value = "reportInsuranceFilter", required = false) String reportInsuranceFilter,
			@RequestParam(value = "reportPage", required = false) String reportPage) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_GLOBAL_BILL);
		GlobalBill globalBill = GlobalBillUtil.getGlobalBill(globalBillId);
		if (globalBill == null) {
			throw new IllegalArgumentException("Global bill not found: " + globalBillId);
		}
		requireInsuranceInScope(globalBill);
		requireCheckerBillLocked(globalBill);
		try {
			if ("refresh".equals(action)) {
				Context.getService(ReconciliationBillingService.class).refreshGlobalBillEtl(globalBillId);
				InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(),
						Context.getMessageSourceService()
								.getMessage("reconciliationapp.billReport.refreshDone"));
			}
			else if ("lock".equals(action)) {
				Context.getService(ReconciliationBillingService.class).lockGlobalBill(globalBillId, reason);
				InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(), "Reconciliation action saved.");
			}
			else if ("unlock".equals(action)) {
				Context.getService(ReconciliationBillingService.class).unlockGlobalBill(globalBillId, reason);
				InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(), "Reconciliation action saved.");
			}
			else if ("mark".equals(action)) {
				ReconciliationItemAdjustment adjustment = new ReconciliationItemAdjustment();
				adjustment.setGlobalBillId(globalBillId);
				adjustment.setPatientServiceBillId(patientServiceBillId);
				adjustment.setStatus(status);
				adjustment.setComment(comment);
				if (ReconciliationAppConstants.STATUS_OVER_BILLED.equals(status)
						&& StringUtils.isNotBlank(adjustedAmount)) {
					adjustment.setAdjustedAmount(new BigDecimal(adjustedAmount.trim()));
				}
				Context.getService(ReconciliationService.class).saveAdjustment(adjustment);
				InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(), "Reconciliation action saved.");
			}
			else if ("unmark".equals(action)) {
				Context.getService(ReconciliationService.class)
						.voidAdjustment(adjustmentId, StringUtils.isNotBlank(reason) ? reason : "Mark removed");
				InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(), "Reconciliation action saved.");
			}
			else {
				throw new IllegalArgumentException("Unsupported action");
			}
		}
		catch (Exception ex) {
			InfoErrorMessageUtil.flashErrorMessage(sessionContext.getSession(),
					StringUtils.isNotBlank(ex.getMessage()) ? ex.getMessage()
							: "Unable to save reconciliation action.");
		}
		Map<String, Object> parameters = new LinkedHashMap<String, Object>();
		parameters.put("globalBillId", globalBillId);
		putIfPresent(parameters, "reportStartDate", ReconciliationPageSupport.firstValue(reportStartDate));
		putIfPresent(parameters, "reportEndDate", ReconciliationPageSupport.firstValue(reportEndDate));
		putIfPresent(parameters, "reportInsuranceFilter",
				ReconciliationPageSupport.firstValue(reportInsuranceFilter));
		putIfPresent(parameters, "reportPage", ReconciliationPageSupport.firstValue(reportPage));
		return "redirect:" + ui.pageLinkWithoutContextPath("reconciliationapp", "globalBill", parameters);
	}

	private static void requireCheckerBillLocked(GlobalBill globalBill) {
		if (ReconciliationPrivilegeHelper.checkerWaitsForLock() && !globalBill.isRecoveryLocked()) {
			throw new APIAuthenticationException(Context.getMessageSourceService()
					.getMessage("reconciliationapp.globalBill.lockedRequired"));
		}
	}

	private static void requireInsuranceInScope(GlobalBill globalBill) {
		InsuranceScope scope = Context.getService(ReconciliationService.class).getCurrentInsuranceScope();
		Integer insuranceId = globalBill.getInsurance() == null ? null : globalBill.getInsurance().getInsuranceId();
		if (!scope.allowsInsurance(insuranceId)) {
			throw new APIAuthenticationException(Context.getMessageSourceService()
					.getMessage("reconciliationapp.scope.notAssigned"));
		}
	}

	private static void addReturnParams(PageModel model, String startDate, String endDate, String insuranceFilter,
			String page) {
		String cleanStart = ReconciliationPageSupport.firstValue(startDate);
		String cleanEnd = ReconciliationPageSupport.firstValue(endDate);
		String cleanInsurance = ReconciliationPageSupport.firstValue(insuranceFilter);
		String cleanPage = ReconciliationPageSupport.firstValue(page);
		model.addAttribute("returnStartDate", cleanStart == null ? "" : cleanStart);
		model.addAttribute("returnEndDate", cleanEnd == null ? "" : cleanEnd);
		model.addAttribute("returnInsuranceFilter", cleanInsurance == null ? "" : cleanInsurance);
		model.addAttribute("returnPage", cleanPage == null ? "" : cleanPage);
	}

	private static String firstNonBlank(String preferred, String fallback) {
		String first = ReconciliationPageSupport.firstValue(preferred);
		return first != null ? first : ReconciliationPageSupport.firstValue(fallback);
	}

	private static void putIfPresent(Map<String, Object> parameters, String key, String value) {
		if (StringUtils.isNotBlank(value)) {
			parameters.put(key, value);
		}
	}

	private static boolean isHeaderIncomplete(BillReportItem header) {
		if (header == null) {
			return true;
		}
		if (isBlank(header.getPatientId()) || isBlank(header.getPatientNames()) || isBlank(header.getPatientNid())
				|| header.getPatientDob() == null || isBlank(header.getPatientGender())
				|| isBlank(header.getInsuranceName()) || isBlank(header.getSocialRegistryLevel())
				|| isBlank(header.getHouseholdHeadNid()) || isBlank(header.getCardNumber())
				|| isBlank(header.getPatientPhoneNumber()) || isBlank(header.getPaymentPhoneNumber())
				|| isBlank(header.getProviderName()) || isBlank(header.getProviderQualification())
				|| isBlank(header.getProviderPhoneNumber()) || isBlank(header.getProviderRegistrationNumber())
				|| isBlank(header.getPrimaryWorkingDiagnosis())
				|| isBlank(header.getPrimaryConfirmedByLabImaging()) || isBlank(header.getIcd11Code())) {
			return true;
		}
		if (isTransferPresent(header.getTransferAvailable())
				&& (isBlank(header.getTransferId()) || isBlank(header.getTransferValidity()))) {
			return true;
		}
		return false;
	}

	private static boolean isTransferPresent(String transferAvailable) {
		if (StringUtils.isBlank(transferAvailable)) {
			return false;
		}
		String value = transferAvailable.trim();
		return "yes".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equals(value)
				|| "y".equalsIgnoreCase(value);
	}

	private static boolean isBlank(String value) {
		return StringUtils.isBlank(value);
	}

	private List<PatientServiceBill> billItems(GlobalBill globalBill) {
		List<PatientServiceBill> items = new ArrayList<PatientServiceBill>();
		if (globalBill.getConsommations() == null || globalBill.getConsommations().isEmpty()) {
			List<Consommation> loaded = Context.getService(BillingService.class)
					.getAllConsommationByGlobalBill(globalBill);
			if (loaded != null) {
				globalBill.setConsommations(new LinkedHashSet<Consommation>(loaded));
			}
		}
		if (globalBill.getConsommations() != null) {
			for (Consommation consommation : globalBill.getConsommations()) {
				if (consommation != null && !Boolean.TRUE.equals(consommation.getVoided())
						&& consommation.getBillItems() != null) {
					for (PatientServiceBill item : consommation.getBillItems()) {
						if (item != null && !Boolean.TRUE.equals(item.getVoided())) {
							items.add(item);
						}
					}
				}
			}
		}
		return items;
	}
}
