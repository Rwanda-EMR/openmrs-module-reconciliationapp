package org.openmrs.module.reconciliationapp.api.impl;

import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.apache.commons.lang.StringUtils;
import org.openmrs.User;
import org.openmrs.api.APIAuthenticationException;
import org.openmrs.api.APIException;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.model.Insurance;
import org.openmrs.module.mohbilling.model.InsuranceReportGroup;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationAppConstants;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.reconciliationapp.api.InsuranceScope;
import org.openmrs.module.reconciliationapp.api.ReconciliationService;
import org.openmrs.module.mohbilling.businesslogic.GlobalBillUtil;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.reconciliationapp.api.dao.ReconciliationDao;
import org.openmrs.module.reconciliationapp.model.ReconciliationChecker;
import org.openmrs.module.reconciliationapp.model.ReconciliationGbComment;
import org.openmrs.module.reconciliationapp.model.ReconciliationItemAdjustment;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class ReconciliationServiceImpl implements ReconciliationService {

	private ReconciliationDao reconciliationDao;

	public void setReconciliationDao(ReconciliationDao reconciliationDao) {
		this.reconciliationDao = reconciliationDao;
	}

	@Override
	public List<ReconciliationGbComment> getComments(Integer globalBillId) {
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_GLOBAL_BILL);
		requireId(globalBillId, "Global bill id");
		return reconciliationDao.getComments(globalBillId, false);
	}

	@Override
	public ReconciliationGbComment saveComment(ReconciliationGbComment comment) {
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_COMMENT);
		if (comment == null || comment.getGlobalBillId() == null || StringUtils.isBlank(comment.getComment())) {
			throw new APIException("Global bill id and comment are required");
		}
		User user = Context.getAuthenticatedUser();
		Date now = new Date();
		comment.setComment(comment.getComment().trim());
		if (comment.getId() == null) {
			comment.setUuid(UUID.randomUUID().toString());
			comment.setCreator(user);
			comment.setDateCreated(now);
			comment.setVoided(false);
		}
		else {
			comment.setChangedBy(user);
			comment.setDateChanged(now);
		}
		return reconciliationDao.saveComment(comment);
	}

	@Override
	public List<ReconciliationItemAdjustment> getAdjustments(Integer globalBillId) {
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_GLOBAL_BILL);
		requireId(globalBillId, "Global bill id");
		return reconciliationDao.getAdjustments(globalBillId, false);
	}

	@Override
	public ReconciliationItemAdjustment saveAdjustment(ReconciliationItemAdjustment adjustment) {
		ReconciliationPrivilegeHelper.requireCanMarkItems();
		if (adjustment == null || adjustment.getGlobalBillId() == null
				|| adjustment.getPatientServiceBillId() == null
				|| !ReconciliationAppConstants.isValidAdjustmentStatus(adjustment.getStatus())) {
			throw new APIException("Global bill, bill item, and a valid adjustment status are required");
		}
		requireRecoveryLocked(adjustment.getGlobalBillId());
		requireInsuranceInScope(adjustment.getGlobalBillId());
		if (ReconciliationAppConstants.STATUS_OVER_BILLED.equals(adjustment.getStatus())
				&& adjustment.getAdjustedAmount() == null) {
			throw new APIException("Adjusted amount is required when marking an item as OVER_BILLED");
		}
		if (ReconciliationAppConstants.STATUS_ELIGIBLE.equals(adjustment.getStatus())
				|| ReconciliationAppConstants.STATUS_NOT_ELIGIBLE.equals(adjustment.getStatus())) {
			adjustment.setAdjustedAmount(null);
		}
		adjustment.setComment(StringUtils.trimToNull(adjustment.getComment()));
		ReconciliationItemAdjustment active = reconciliationDao
				.getActiveAdjustmentForItem(adjustment.getPatientServiceBillId());
		if (active != null && (adjustment.getId() == null || !active.getId().equals(adjustment.getId()))) {
			throw new APIException("This bill item already has an active reconciliation adjustment");
		}
		User user = Context.getAuthenticatedUser();
		Date now = new Date();
		if (adjustment.getId() == null) {
			adjustment.setUuid(UUID.randomUUID().toString());
			adjustment.setCreator(user);
			adjustment.setDateCreated(now);
			adjustment.setVoided(false);
		}
		else {
			adjustment.setChangedBy(user);
			adjustment.setDateChanged(now);
		}
		return reconciliationDao.saveAdjustment(adjustment);
	}

	@Override
	public ReconciliationItemAdjustment voidAdjustment(Integer adjustmentId, String reason) {
		ReconciliationPrivilegeHelper.requireCanMarkItems();
		ReconciliationItemAdjustment adjustment = reconciliationDao.getAdjustment(adjustmentId);
		if (adjustment == null) {
			throw new APIException("Reconciliation adjustment not found");
		}
		requireRecoveryLocked(adjustment.getGlobalBillId());
		requireInsuranceInScope(adjustment.getGlobalBillId());
		if (StringUtils.isBlank(reason)) {
			throw new APIException("A void reason is required");
		}
		adjustment.setVoided(true);
		adjustment.setVoidedBy(Context.getAuthenticatedUser());
		adjustment.setDateVoided(new Date());
		adjustment.setVoidReason(reason.trim());
		return reconciliationDao.saveAdjustment(adjustment);
	}

	@Override
	public ReconciliationItemAdjustment getAdjustmentForItem(Integer patientServiceBillId) {
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_VIEW_GLOBAL_BILL);
		return reconciliationDao.getActiveAdjustmentForItem(patientServiceBillId);
	}

	@Override
	public List<ReconciliationChecker> getCheckerAssignments(Integer userId) {
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_CONFIGURE_CHECKERS);
		return reconciliationDao.getCheckers(userId, false);
	}

	@Override
	public InsuranceScope getCurrentInsuranceScope() {
		if (!ReconciliationPrivilegeHelper.isRestrictedChecker()) {
			return InsuranceScope.unrestricted();
		}
		User user = Context.getAuthenticatedUser();
		Set<Integer> assigned = new LinkedHashSet<Integer>();
		List<ReconciliationChecker> rows = reconciliationDao.getCheckers(user.getUserId(), false);
		if (rows != null) {
			for (ReconciliationChecker row : rows) {
				if (row.getInsuranceId() != null) {
					assigned.add(row.getInsuranceId());
				}
			}
		}
		Set<Integer> groupIds = new HashSet<Integer>();
		Set<String> groupNames = new HashSet<String>();
		Set<Integer> allowed = new LinkedHashSet<Integer>(assigned);
		for (InsuranceReportGroup group : Context.getService(BillingService.class).getInsuranceReportGroups(false)) {
			if (Collections.disjoint(group.getInsuranceIds(), assigned)) {
				continue;
			}
			groupIds.add(group.getId());
			if (group.getName() != null) {
				groupNames.add(group.getName().trim().toUpperCase(Locale.ROOT));
			}
			allowed.addAll(group.getInsuranceIds());
		}
		return new InsuranceScope(true, assigned, groupIds, groupNames, allowed);
	}

	@Override
	public void saveCheckerInsurances(Integer userId, Collection<Integer> insuranceIds) {
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_CONFIGURE_CHECKERS);
		requireId(userId, "Checker");
		User checker = Context.getUserService().getUser(userId);
		if (checker == null || Boolean.TRUE.equals(checker.getRetired())) {
			throw new APIException("Checker user not found");
		}
		if (!checker.hasRole(ReconciliationAppActivator.ROLE_CHECKER, true)) {
			throw new APIException("User must have the Checker role");
		}
		Set<Integer> wanted = new LinkedHashSet<Integer>();
		if (insuranceIds != null) {
			for (Integer insuranceId : insuranceIds) {
				if (insuranceId != null) {
					Insurance insurance = Context.getService(BillingService.class).getInsurance(insuranceId);
					if (insurance == null || Boolean.TRUE.equals(insurance.isVoided())) {
						throw new APIException("Insurance not found: " + insuranceId);
					}
					wanted.add(insuranceId);
				}
			}
		}
		User actor = Context.getAuthenticatedUser();
		Date now = new Date();
		List<ReconciliationChecker> existing = reconciliationDao.getCheckers(userId, true);
		Map<Integer, ReconciliationChecker> byInsurance = new HashMap<Integer, ReconciliationChecker>();
		for (ReconciliationChecker row : existing) {
			byInsurance.put(row.getInsuranceId(), row);
		}
		for (Integer insuranceId : wanted) {
			ReconciliationChecker row = byInsurance.get(insuranceId);
			if (row == null) {
				row = new ReconciliationChecker();
				row.setUserId(userId);
				row.setInsuranceId(insuranceId);
				row.setUuid(UUID.randomUUID().toString());
				row.setCreator(actor);
				row.setDateCreated(now);
				row.setVoided(false);
				reconciliationDao.saveChecker(row);
			}
			else if (Boolean.TRUE.equals(row.getVoided())) {
				row.setVoided(false);
				row.setVoidedBy(null);
				row.setDateVoided(null);
				row.setVoidReason(null);
				row.setChangedBy(actor);
				row.setDateChanged(now);
				reconciliationDao.saveChecker(row);
			}
		}
		for (ReconciliationChecker row : existing) {
			if (!Boolean.TRUE.equals(row.getVoided()) && !wanted.contains(row.getInsuranceId())) {
				row.setVoided(true);
				row.setVoidedBy(actor);
				row.setDateVoided(now);
				row.setVoidReason("Insurance assignment removed");
				row.setChangedBy(actor);
				row.setDateChanged(now);
				reconciliationDao.saveChecker(row);
			}
		}
	}

	private void requireId(Integer value, String label) {
		if (value == null) {
			throw new APIException(label + " is required");
		}
	}

	private void requireInsuranceInScope(Integer globalBillId) {
		InsuranceScope scope = getCurrentInsuranceScope();
		if (!scope.isRestricted()) {
			return;
		}
		GlobalBill globalBill = GlobalBillUtil.getGlobalBill(globalBillId);
		Integer insuranceId = globalBill == null || globalBill.getInsurance() == null ? null
				: globalBill.getInsurance().getInsuranceId();
		if (!scope.allowsInsurance(insuranceId)) {
			throw new APIAuthenticationException(Context.getMessageSourceService()
					.getMessage("reconciliationapp.scope.notAssigned"));
		}
	}

	private void requireRecoveryLocked(Integer globalBillId) {
		GlobalBill globalBill = GlobalBillUtil.getGlobalBill(globalBillId);
		if (globalBill == null) {
			throw new APIException("Global bill not found");
		}
		if (!globalBill.isRecoveryLocked()) {
			throw new APIException("Verify is only available on recovery-locked bills. Lock the bill first.");
		}
	}

}
