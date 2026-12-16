package org.openmrs.module.reconciliationapp.api.dao;

import java.util.List;

import org.openmrs.module.reconciliationapp.model.ReconciliationChecker;
import org.openmrs.module.reconciliationapp.model.ReconciliationGbComment;
import org.openmrs.module.reconciliationapp.model.ReconciliationItemAdjustment;

public interface ReconciliationDao {

	List<ReconciliationGbComment> getComments(Integer globalBillId, boolean includeVoided);

	ReconciliationGbComment saveComment(ReconciliationGbComment comment);

	List<ReconciliationItemAdjustment> getAdjustments(Integer globalBillId, boolean includeVoided);

	ReconciliationItemAdjustment getAdjustment(Integer adjustmentId);

	ReconciliationItemAdjustment getActiveAdjustmentForItem(Integer patientServiceBillId);

	ReconciliationItemAdjustment saveAdjustment(ReconciliationItemAdjustment adjustment);

	List<ReconciliationChecker> getCheckers(Integer userId, boolean includeVoided);

	ReconciliationChecker getChecker(Integer userId, Integer insuranceId);

	ReconciliationChecker saveChecker(ReconciliationChecker checker);
}
