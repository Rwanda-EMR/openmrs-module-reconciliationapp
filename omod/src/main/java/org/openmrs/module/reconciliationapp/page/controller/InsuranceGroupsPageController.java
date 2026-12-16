package org.openmrs.module.reconciliationapp.page.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.context.Context;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.mohbilling.model.Insurance;
import org.openmrs.module.mohbilling.model.InsuranceReportGroup;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.uicommons.util.InfoErrorMessageUtil;
import org.openmrs.ui.framework.UiUtils;
import org.openmrs.ui.framework.page.PageModel;
import org.springframework.web.bind.annotation.RequestParam;

/** Recovery screen for the insurance groups shown in Bill Report and Insurance Report filters. */
public class InsuranceGroupsPageController {

	public void get(UiSessionContext sessionContext, PageModel model,
			@RequestParam(value = "groupId", required = false) String groupIdParam) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_MANAGE_INSURANCE_GROUPS);
		BillingService billingService = Context.getService(BillingService.class);
		List<InsuranceReportGroup> groups = billingService.getInsuranceReportGroups(false);
		Integer requestedId = parseId(ReconciliationPageSupport.firstValue(groupIdParam));
		InsuranceReportGroup selected = groups.isEmpty() ? null : groups.get(0);
		Map<Integer, String> groupByInsurance = new HashMap<Integer, String>();
		for (InsuranceReportGroup group : groups) {
			if (group.getId().equals(requestedId)) {
				selected = group;
			}
			for (Integer insuranceId : group.getInsuranceIds()) {
				groupByInsurance.put(insuranceId, group.getName());
			}
		}
		model.addAttribute("groups", groups);
		model.addAttribute("selectedGroup", selected);
		model.addAttribute("selectedInsuranceIds",
				selected == null ? new HashSet<Integer>() : new HashSet<Integer>(selected.getInsuranceIds()));
		model.addAttribute("insurances", activeInsurances());
		model.addAttribute("groupByInsurance", groupByInsurance);
	}

	public String post(UiSessionContext sessionContext, UiUtils ui,
			@RequestParam("action") String action,
			@RequestParam(value = "groupId", required = false) String groupIdParam,
			@RequestParam(value = "name", required = false) String name,
			@RequestParam(value = "sortWeight", required = false) String sortWeight,
			@RequestParam(value = "reason", required = false) String reason,
			@RequestParam(value = "insuranceId", required = false) String[] insuranceId) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_MANAGE_INSURANCE_GROUPS);
		BillingService billingService = Context.getService(BillingService.class);
		Integer groupId = parseId(ReconciliationPageSupport.firstValue(groupIdParam));
		String cleanAction = StringUtils.trimToEmpty(ReconciliationPageSupport.firstValue(action));
		try {
			if ("create".equals(cleanAction)) {
				groupId = billingService.saveInsuranceReportGroup(null, name, parseId(sortWeight)).getId();
				flash(sessionContext, "reconciliationapp.insuranceGroups.created");
			}
			else if ("save".equals(cleanAction)) {
				billingService.saveInsuranceReportGroup(groupId, name, parseId(sortWeight));
				flash(sessionContext, "reconciliationapp.insuranceGroups.saved");
			}
			else if ("members".equals(cleanAction)) {
				List<Integer> ids = new ArrayList<Integer>();
				if (insuranceId != null) {
					for (String value : insuranceId) {
						Integer id = parseId(value);
						if (id != null) {
							ids.add(id);
						}
					}
				}
				billingService.setInsuranceReportGroupMembers(groupId, ids);
				flash(sessionContext, "reconciliationapp.insuranceGroups.membersSaved");
			}
			else if ("retire".equals(cleanAction)) {
				billingService.retireInsuranceReportGroup(groupId, reason);
				groupId = null;
				flash(sessionContext, "reconciliationapp.insuranceGroups.retired");
			}
		}
		catch (Exception ex) {
			InfoErrorMessageUtil.flashErrorMessage(sessionContext.getSession(),
					StringUtils.isNotBlank(ex.getMessage()) ? ex.getMessage() : "Unable to save the insurance group.");
		}
		Map<String, Object> parameters = new LinkedHashMap<String, Object>();
		if (groupId != null) {
			parameters.put("groupId", groupId);
		}
		return "redirect:" + ui.pageLinkWithoutContextPath("reconciliationapp", "insuranceGroups", parameters);
	}

	private static void flash(UiSessionContext sessionContext, String code) {
		InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(),
				Context.getMessageSourceService().getMessage(code));
	}

	private static Integer parseId(String value) {
		if (StringUtils.isBlank(value)) {
			return null;
		}
		try {
			return Integer.valueOf(value.trim());
		}
		catch (NumberFormatException ex) {
			return null;
		}
	}

	private static List<Insurance> activeInsurances() {
		List<Insurance> insurances = Context.getService(BillingService.class).getAllInsurances();
		List<Insurance> active = new ArrayList<Insurance>();
		if (insurances != null) {
			for (Insurance insurance : insurances) {
				if (insurance != null && insurance.getInsuranceId() != null
						&& !Boolean.TRUE.equals(insurance.isVoided())) {
					active.add(insurance);
				}
			}
		}
		Collections.sort(active, new Comparator<Insurance>() {
			@Override
			public int compare(Insurance left, Insurance right) {
				return StringUtils.defaultString(left.getName()).compareToIgnoreCase(
						StringUtils.defaultString(right.getName()));
			}
		});
		return active;
	}
}
