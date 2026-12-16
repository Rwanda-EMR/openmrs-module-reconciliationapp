package org.openmrs.module.reconciliationapp.api;

import java.util.Collection;

import org.openmrs.module.mohbilling.model.GlobalBill;

public interface ReconciliationBillingService {

	GlobalBill lockGlobalBill(Integer globalBillId, String reason);

	/**
	 * Locks the given bills for a Recovery user who has
	 * {@code Task: reconciliationapp.lockBill}. Each bill is locked by the billing module.
	 */
	BillLockResult lockReportBills(Collection<Integer> globalBillIds, String reason);

	GlobalBill unlockGlobalBill(Integer globalBillId, String reason);

	/**
	 * Synchronously rematerializes Bill Report ETL and Insurance Report ETL for one
	 * global bill. Restricted to the Recovery role.
	 */
	void refreshGlobalBillEtl(Integer globalBillId);

	/**
	 * Imaging and procedure hop-service ids used by the Insurance Report category rules.
	 */
	InsuranceCategoryServiceIds insuranceCategoryServiceIds();
}
