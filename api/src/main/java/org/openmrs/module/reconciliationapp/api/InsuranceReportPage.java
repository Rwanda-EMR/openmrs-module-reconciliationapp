package org.openmrs.module.reconciliationapp.api;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.openmrs.module.mohbilling.model.InsuranceReportItem;

/**
 * One page of the Insurance Report, paged by voucher (global bill). A voucher may span several
 * month rows, so counts are in vouchers, not rows.
 */
public class InsuranceReportPage {

	private final List<InsuranceReportItem> rows;
	private final int totalCount;
	private final int page;
	private final int pageSize;
	private final int vouchersOnPage;

	public InsuranceReportPage(List<InsuranceReportItem> rows, int totalCount, int page, int pageSize) {
		this.rows = rows == null ? Collections.<InsuranceReportItem>emptyList() : rows;
		this.totalCount = Math.max(0, totalCount);
		this.page = page > 0 ? page : 1;
		this.pageSize = pageSize > 0 ? pageSize : 100;
		Set<Integer> vouchers = new LinkedHashSet<Integer>();
		for (InsuranceReportItem row : this.rows) {
			if (row != null && row.getGlobalBillId() != null) {
				vouchers.add(row.getGlobalBillId());
			}
		}
		this.vouchersOnPage = vouchers.size();
	}

	public List<InsuranceReportItem> getRows() {
		return rows;
	}

	public int getTotalCount() {
		return totalCount;
	}

	public int getPage() {
		return page;
	}

	public int getPageSize() {
		return pageSize;
	}

	public int getTotalPages() {
		if (totalCount <= 0) {
			return 1;
		}
		return (int) Math.ceil(totalCount / (double) pageSize);
	}

	public int getFromIndex() {
		if (totalCount <= 0 || vouchersOnPage == 0) {
			return 0;
		}
		return ((page - 1) * pageSize) + 1;
	}

	public int getToIndex() {
		if (totalCount <= 0 || vouchersOnPage == 0) {
			return 0;
		}
		return ((page - 1) * pageSize) + vouchersOnPage;
	}
}
