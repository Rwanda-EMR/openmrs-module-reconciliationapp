package org.openmrs.module.reconciliationapp;

public final class ReconciliationAppConstants {

	public static final String STATUS_ELIGIBLE = "ELIGIBLE";
	public static final String STATUS_NOT_ELIGIBLE = "NOT_ELIGIBLE";
	public static final String STATUS_OVER_BILLED = "OVER_BILLED";

	private ReconciliationAppConstants() {
	}

	public static boolean isValidAdjustmentStatus(String status) {
		return STATUS_ELIGIBLE.equals(status) || STATUS_NOT_ELIGIBLE.equals(status)
				|| STATUS_OVER_BILLED.equals(status);
	}
}
