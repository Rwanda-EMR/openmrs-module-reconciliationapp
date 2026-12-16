package org.openmrs.module.reconciliationapp.api.impl;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;

import org.apache.commons.lang.StringUtils;
import org.openmrs.api.APIException;
import org.openmrs.api.AdministrationService;
import org.openmrs.api.context.Context;
import org.openmrs.module.mohbilling.businesslogic.BillingConstants;
import org.openmrs.module.mohbilling.businesslogic.GlobalBillUtil;
import org.openmrs.module.mohbilling.model.Admission;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.service.BillingService;
import org.openmrs.module.reconciliationapp.ReconciliationAppActivator;
import org.openmrs.module.reconciliationapp.ReconciliationPrivilegeHelper;
import org.openmrs.module.reconciliationapp.api.BillLockResult;
import org.openmrs.module.reconciliationapp.api.InsuranceCategoryServiceIds;
import org.openmrs.module.reconciliationapp.api.ReconciliationBillingService;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class ReconciliationBillingServiceImpl implements ReconciliationBillingService {

	@Override
	public GlobalBill lockGlobalBill(Integer globalBillId, String reason) {
		ReconciliationPrivilegeHelper.requireCanLockBills();
		return Context.getService(BillingService.class).lockGlobalBillForRecovery(globalBillId, reason);
	}

	@Override
	public BillLockResult lockReportBills(Collection<Integer> globalBillIds, String reason) {
		ReconciliationPrivilegeHelper.requireCanLockBills();
		if (StringUtils.isBlank(reason)) {
			throw new APIException("A recovery lock reason is required");
		}
		Set<Integer> ids = new LinkedHashSet<Integer>();
		if (globalBillIds != null) {
			for (Integer globalBillId : globalBillIds) {
				if (globalBillId != null) {
					ids.add(globalBillId);
				}
			}
		}
		if (ids.isEmpty()) {
			throw new APIException("Select at least one open bill to lock");
		}
		BillingService billingService = Context.getService(BillingService.class);
		int locked = 0;
		int skipped = 0;
		APIException lastError = null;
		for (Integer globalBillId : ids) {
			try {
				billingService.lockGlobalBillForRecovery(globalBillId, reason);
				locked++;
			}
			catch (APIException ex) {
				if (ex.getMessage() != null && ex.getMessage().contains("already recovery locked")) {
					skipped++;
				}
				else {
					lastError = ex;
				}
			}
		}
		if (locked == 0 && lastError != null) {
			throw lastError;
		}
		if (locked == 0 && skipped == ids.size()) {
			throw new APIException("The selected bills are already recovery locked");
		}
		return new BillLockResult(locked, skipped, lastError == null ? null : lastError.getMessage());
	}

	@Override
	public GlobalBill unlockGlobalBill(Integer globalBillId, String reason) {
		ReconciliationPrivilegeHelper.requirePrivilege(ReconciliationAppActivator.PRIVILEGE_UNLOCK);
		GlobalBill globalBill = requireGlobalBill(globalBillId);
		if (StringUtils.isBlank(reason)) {
			throw new APIException("An unlock reason is required");
		}
		globalBill.setRecoveryLocked(Boolean.FALSE);
		globalBill.setRecoveryLockedBy(null);
		globalBill.setRecoveryLockedDate(null);
		globalBill.setRecoveryLockReason("Unlocked: " + reason.trim());
		return GlobalBillUtil.saveGlobalBill(globalBill);
	}

	@Override
	public void refreshGlobalBillEtl(Integer globalBillId) {
		ReconciliationPrivilegeHelper.requireCanRefreshEtl();
		GlobalBill globalBill = requireGlobalBill(globalBillId);
		Admission admission = globalBill.getAdmission();
		if (admission == null || admission.getAdmissionId() == null) {
			throw new APIException("Admission is required to refresh Bill Report ETL for global bill "
					+ globalBillId);
		}
		BillingService billingService = Context.getService(BillingService.class);
		billingService.refreshBillReportEtlForAdmission(admission.getAdmissionId());
		InsuranceEtlParams params = insuranceEtlParams();
		billingService.refreshInsuranceReportEtlForGlobalBill(globalBillId, params.imaging, params.procedures,
				params.etlStart);
	}

	private GlobalBill requireGlobalBill(Integer globalBillId) {
		if (globalBillId == null) {
			throw new APIException("Global bill id is required");
		}
		GlobalBill globalBill = GlobalBillUtil.getGlobalBill(globalBillId);
		if (globalBill == null) {
			throw new APIException("Global bill not found: " + globalBillId);
		}
		return globalBill;
	}

	@Override
	@Transactional(readOnly = true)
	public InsuranceCategoryServiceIds insuranceCategoryServiceIds() {
		ServiceIdLists lists = serviceIdLists();
		return InsuranceCategoryServiceIds.fromCommaSeparated(lists.imaging, lists.procedures);
	}

	private static InsuranceEtlParams insuranceEtlParams() {
		ServiceIdLists lists = serviceIdLists();
		return new InsuranceEtlParams(lists.imaging, lists.procedures, insuranceEtlStartDate());
	}

	private static ServiceIdLists serviceIdLists() {
		AdministrationService admin = Context.getAdministrationService();
		String imaging = normalizeServiceIds(admin.getGlobalProperty(
				BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_IMAGING_SERVICES, "7,23"));
		String procedures = normalizeServiceIds(admin.getGlobalProperty(
				BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_PROCEDURE_SERVICES,
				"8,9,11,12,13,16,18,21"));
		String cfg = admin.getGlobalProperty(
				BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_LOADED_SERVICE_CONFIGURATION, "");
		if (StringUtils.isNotBlank(cfg)) {
			String fromCfgImaging = tokenValue(cfg, "IMAGING=");
			String fromCfgProcedures = tokenValue(cfg, "PROCEDURES=");
			if (StringUtils.isNotBlank(fromCfgImaging)) {
				imaging = fromCfgImaging;
			}
			if (StringUtils.isNotBlank(fromCfgProcedures)) {
				procedures = fromCfgProcedures;
			}
		}
		return new ServiceIdLists(imaging, procedures);
	}

	static Date insuranceEtlStartDate() {
		return parseStartDate(Context.getAdministrationService().getGlobalProperty(
				BillingConstants.GLOBAL_PROPERTY_INSURANCE_REPORT_ETL_START_DATE,
				BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE));
	}

	private static String normalizeServiceIds(String value) {
		return StringUtils.trimToEmpty(value).replace(" ", "");
	}

	private static String tokenValue(String configuration, String token) {
		if (StringUtils.isBlank(configuration) || StringUtils.isBlank(token)) {
			return null;
		}
		int start = configuration.indexOf(token);
		if (start < 0) {
			return null;
		}
		start += token.length();
		int end = configuration.indexOf(';', start);
		if (end < 0) {
			end = configuration.length();
		}
		return normalizeServiceIds(configuration.substring(start, end));
	}

	private static Date parseStartDate(String value) {
		String normalized = StringUtils.isBlank(value)
				? BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE
				: value.trim();
		try {
			return new SimpleDateFormat("yyyy-MM-dd").parse(normalized);
		}
		catch (ParseException ex) {
			try {
				return new SimpleDateFormat("yyyy-MM-dd")
						.parse(BillingConstants.DEFAULT_INSURANCE_REPORT_ETL_START_DATE);
			}
			catch (ParseException ignored) {
				return new Date(0L);
			}
		}
	}

	private static final class ServiceIdLists {
		private final String imaging;
		private final String procedures;

		private ServiceIdLists(String imaging, String procedures) {
			this.imaging = imaging;
			this.procedures = procedures;
		}
	}

	private static final class InsuranceEtlParams {
		private final String imaging;
		private final String procedures;
		private final Date etlStart;

		private InsuranceEtlParams(String imaging, String procedures, Date etlStart) {
			this.imaging = imaging;
			this.procedures = procedures;
			this.etlStart = etlStart;
		}
	}
}
