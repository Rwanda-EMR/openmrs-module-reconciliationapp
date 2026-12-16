package org.openmrs.module.reconciliationapp.api;

import java.util.Collections;
import java.util.List;

import org.openmrs.module.reconciliationapp.model.ReconciliationBillSummary;

public class BillSummaryPage {

	private final List<ReconciliationBillSummary> summaries;
	private final int totalCount;
	private final int page;
	private final int pageSize;

	public BillSummaryPage(List<ReconciliationBillSummary> summaries, int totalCount, int page, int pageSize) {
		this.summaries = summaries == null ? Collections.<ReconciliationBillSummary>emptyList() : summaries;
		this.totalCount = Math.max(0, totalCount);
		this.page = page > 0 ? page : 1;
		this.pageSize = pageSize > 0 ? pageSize : 100;
	}

	public List<ReconciliationBillSummary> getSummaries() {
		return summaries;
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
		if (totalCount <= 0 || summaries.isEmpty()) {
			return 0;
		}
		return ((page - 1) * pageSize) + 1;
	}

	public int getToIndex() {
		if (totalCount <= 0 || summaries.isEmpty()) {
			return 0;
		}
		return ((page - 1) * pageSize) + summaries.size();
	}
}
