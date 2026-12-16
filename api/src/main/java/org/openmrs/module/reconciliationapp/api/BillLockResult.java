package org.openmrs.module.reconciliationapp.api;

public class BillLockResult {

	private final int locked;
	private final int skipped;
	private final String failure;

	public BillLockResult(int locked, int skipped, String failure) {
		this.locked = locked;
		this.skipped = skipped;
		this.failure = failure;
	}

	public int getLocked() {
		return locked;
	}

	public int getSkipped() {
		return skipped;
	}

	public String getFailure() {
		return failure;
	}
}
