package org.openmrs.module.reconciliationapp.api;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.openmrs.module.mohbilling.model.BillReportItem;
import org.openmrs.module.mohbilling.model.InsuranceReport;
import org.openmrs.module.mohbilling.model.InsuranceReportItem;
import org.openmrs.module.reconciliationapp.model.ReconciliationBillSummary;

public interface ReconciliationReportService {

	int DEFAULT_BILL_SUMMARY_PAGE_SIZE = 100;

	int DEFAULT_INSURANCE_REPORT_PAGE_SIZE = 100;

	List<BillReportItem> loadBillReport(Date startDate, Date endDate, String insuranceFilter);

	List<ReconciliationBillSummary> loadBillSummary(Date startDate, Date endDate, String insuranceFilter);

	BillSummaryPage loadBillSummaryPage(Date startDate, Date endDate, String insuranceFilter, int page,
			int pageSize);

	InsuranceReport loadInsuranceReport(Date startDate, Date endDate, String insuranceFilter);

	/**
	 * One page of the Insurance Report, paged in SQL by voucher ({@code pageSize} vouchers per page).
	 */
	InsuranceReportPage loadInsuranceReportPage(Date startDate, Date endDate, String insuranceFilter, int page,
			int pageSize);

	/**
	 * Compares Insurance Report rows with Bill Report ETL totals per global bill. Returns only
	 * mismatched global bills; reasons are filled for users allowed to refresh ETL.
	 */
	Map<Integer, ReconciliationBillSummary> findInsuranceReportMismatches(List<InsuranceReportItem> rows,
			Date startDate, Date endDate);

	/**
	 * Recovery voucher search: the whole-voucher Bill Report summary row in any month, or null when the
	 * voucher has no Bill ETL rows. {@code startDate}/{@code endDate} only feed the mismatch reasons.
	 */
	ReconciliationBillSummary loadBillSummaryForGlobalBill(Integer globalBillId, Date startDate, Date endDate);

	/** Recovery voucher search: every Insurance Report month slice of one voucher. */
	List<InsuranceReportItem> loadInsuranceReportForGlobalBill(Integer globalBillId);
}
