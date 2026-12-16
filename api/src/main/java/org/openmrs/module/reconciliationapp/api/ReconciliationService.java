package org.openmrs.module.reconciliationapp.api;

import java.util.Collection;
import java.util.List;

import org.openmrs.module.reconciliationapp.model.ReconciliationChecker;
import org.openmrs.module.reconciliationapp.model.ReconciliationGbComment;
import org.openmrs.module.reconciliationapp.model.ReconciliationItemAdjustment;

public interface ReconciliationService {

	List<ReconciliationGbComment> getComments(Integer globalBillId);

	ReconciliationGbComment saveComment(ReconciliationGbComment comment);

	List<ReconciliationItemAdjustment> getAdjustments(Integer globalBillId);

	ReconciliationItemAdjustment saveAdjustment(ReconciliationItemAdjustment adjustment);

	ReconciliationItemAdjustment voidAdjustment(Integer adjustmentId, String reason);

	ReconciliationItemAdjustment getAdjustmentForItem(Integer patientServiceBillId);

	List<ReconciliationChecker> getCheckerAssignments(Integer userId);

	/**
	 * Insurers the authenticated user may see. Unrestricted for Recovery, superusers, and anyone
	 * who is not a Checker.
	 */
	InsuranceScope getCurrentInsuranceScope();

	void saveCheckerInsurances(Integer userId, Collection<Integer> insuranceIds);
}
