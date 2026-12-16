package org.openmrs.module.reconciliationapp.page.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang.StringUtils;
import org.openmrs.Role;
import org.openmrs.User;
import org.openmrs.api.context.Context;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.mohbilling.model.Insurance;
import org.openmrs.module.mohbilling.model.InsuranceReportGroup;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.reconciliationapp.api.ReconciliationService;
import org.openmrs.module.reconciliationapp.model.ReconciliationChecker;
import org.openmrs.module.uicommons.util.InfoErrorMessageUtil;
import org.openmrs.ui.framework.UiUtils;
import org.openmrs.ui.framework.page.PageModel;
import org.springframework.web.bind.annotation.RequestParam;

public class CheckerPageController {

	public void get(UiSessionContext sessionContext, PageModel model,
			@RequestParam(value = "userId", required = false) Integer userId) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_CONFIGURE_CHECKERS);
		List<User> checkers = checkerUsers();
		Map<Integer, String> groupByInsurance = new HashMap<Integer, String>();
		for (InsuranceReportGroup group : Context.getService(BillingService.class).getInsuranceReportGroups(false)) {
			for (Integer insuranceId : group.getInsuranceIds()) {
				groupByInsurance.put(insuranceId, group.getName());
			}
		}
		List<Insurance> insurances = activeInsurances(groupByInsurance);
		Map<Integer, Insurance> insuranceById = new HashMap<Integer, Insurance>();
		Map<Integer, String> insuranceLabels = new HashMap<Integer, String>();
		for (Insurance insurance : insurances) {
			insuranceById.put(insurance.getInsuranceId(), insurance);
			insuranceLabels.put(insurance.getInsuranceId(), insuranceLabel(insurance, groupByInsurance));
		}
		Map<Integer, List<String>> namesByUser = new HashMap<Integer, List<String>>();
		Map<Integer, Set<Integer>> idsByUser = new HashMap<Integer, Set<Integer>>();
		for (ReconciliationChecker assignment : Context.getService(ReconciliationService.class)
				.getCheckerAssignments(null)) {
			List<String> names = namesByUser.get(assignment.getUserId());
			if (names == null) {
				names = new ArrayList<String>();
				namesByUser.put(assignment.getUserId(), names);
			}
			Set<Integer> ids = idsByUser.get(assignment.getUserId());
			if (ids == null) {
				ids = new HashSet<Integer>();
				idsByUser.put(assignment.getUserId(), ids);
			}
			ids.add(assignment.getInsuranceId());
			Insurance insurance = insuranceById.get(assignment.getInsuranceId());
			if (insurance == null) {
				insurance = Context.getService(BillingService.class).getInsurance(assignment.getInsuranceId());
			}
			names.add(insurance == null ? String.valueOf(assignment.getInsuranceId())
					: insuranceLabel(insurance, groupByInsurance));
		}
		List<CheckerRow> rows = new ArrayList<CheckerRow>();
		Integer selectedUserId = null;
		for (User checker : checkers) {
			if (checker.getUserId().equals(userId)) {
				selectedUserId = checker.getUserId();
			}
			List<String> names = namesByUser.get(checker.getUserId());
			if (names != null) {
				Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
			}
			rows.add(new CheckerRow(checker.getUserId(), displayName(checker), checker.getUsername(),
					names == null ? "" : StringUtils.join(names, ", ")));
		}
		if (selectedUserId == null && !rows.isEmpty()) {
			selectedUserId = rows.get(0).getUserId();
		}
		Set<Integer> selectedInsuranceIds = selectedUserId == null ? new HashSet<Integer>()
				: idsByUser.get(selectedUserId);
		model.addAttribute("checkers", rows);
		model.addAttribute("insurances", insurances);
		model.addAttribute("insuranceLabels", insuranceLabels);
		model.addAttribute("selectedUserId", selectedUserId);
		model.addAttribute("selectedInsuranceIds",
				selectedInsuranceIds == null ? new HashSet<Integer>() : selectedInsuranceIds);
	}

	public String post(UiSessionContext sessionContext, UiUtils ui,
			@RequestParam("userId") Integer userId,
			@RequestParam(value = "insuranceId", required = false) String[] insuranceId) {
		sessionContext.requireAuthentication();
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_CONFIGURE_CHECKERS);
		try {
			List<Integer> insuranceIds = new ArrayList<Integer>();
			if (insuranceId != null) {
				for (String value : insuranceId) {
					if (StringUtils.isNotBlank(value)) {
						insuranceIds.add(Integer.valueOf(value.trim()));
					}
				}
			}
			Context.getService(ReconciliationService.class).saveCheckerInsurances(userId, insuranceIds);
			InfoErrorMessageUtil.flashInfoMessage(sessionContext.getSession(),
					Context.getMessageSourceService().getMessage("reconciliationapp.checkers.saved"));
		}
		catch (Exception ex) {
			InfoErrorMessageUtil.flashErrorMessage(sessionContext.getSession(),
					StringUtils.isNotBlank(ex.getMessage()) ? ex.getMessage()
							: "Unable to save checker assignments.");
		}
		Map<String, Object> parameters = new LinkedHashMap<String, Object>();
		parameters.put("userId", userId);
		return "redirect:" + ui.pageLinkWithoutContextPath("reconciliationapp", "checker", parameters);
	}

	private List<User> checkerUsers() {
		Role role = Context.getUserService().getRole(ReconciliationAppActivator.ROLE_CHECKER);
		List<User> users = role == null ? new ArrayList<User>()
				: Context.getUserService().getUsersByRole(role);
		if (users == null) {
			users = new ArrayList<User>();
		}
		List<User> active = new ArrayList<User>();
		for (User user : users) {
			if (user != null && !Boolean.TRUE.equals(user.getRetired())) {
				active.add(user);
			}
		}
		Collections.sort(active, new Comparator<User>() {
			@Override
			public int compare(User left, User right) {
				return displayName(left).compareToIgnoreCase(displayName(right));
			}
		});
		return active;
	}

	private List<Insurance> activeInsurances(final Map<Integer, String> groupByInsurance) {
		List<Insurance> insurances = Context.getService(BillingService.class).getAllInsurances();
		List<Insurance> active = new ArrayList<Insurance>();
		if (insurances != null) {
			for (Insurance insurance : insurances) {
				if (insurance != null && !Boolean.TRUE.equals(insurance.isVoided())) {
					active.add(insurance);
				}
			}
		}
		Collections.sort(active, new Comparator<Insurance>() {
			@Override
			public int compare(Insurance left, Insurance right) {
				return insuranceLabel(left, groupByInsurance)
						.compareToIgnoreCase(insuranceLabel(right, groupByInsurance));
			}
		});
		return active;
	}

	private static String displayName(User user) {
		if (user.getPersonName() != null && StringUtils.isNotBlank(user.getPersonName().getFullName())) {
			return user.getPersonName().getFullName();
		}
		return user.getUsername();
	}

	private static String insuranceLabel(Insurance insurance, Map<Integer, String> groupByInsurance) {
		String name = insurance.getName() == null ? "" : insurance.getName();
		String group = groupByInsurance.get(insurance.getInsuranceId());
		return StringUtils.isNotBlank(group) ? name + " (" + group + ")" : name;
	}

	public static class CheckerRow {

		private final Integer userId;
		private final String displayName;
		private final String username;
		private final String insurances;

		public CheckerRow(Integer userId, String displayName, String username, String insurances) {
			this.userId = userId;
			this.displayName = displayName;
			this.username = username;
			this.insurances = insurances;
		}

		public Integer getUserId() {
			return userId;
		}

		public String getDisplayName() {
			return displayName;
		}

		public String getUsername() {
			return username;
		}

		public String getInsurances() {
			return insurances;
		}
	}
}
