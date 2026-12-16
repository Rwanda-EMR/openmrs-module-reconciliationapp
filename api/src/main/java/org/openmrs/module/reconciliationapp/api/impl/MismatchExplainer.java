package org.openmrs.module.reconciliationapp.api.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.openmrs.module.mohbilling.model.ReconciliationMismatchDiagnostic;
import org.openmrs.module.reconciliationapp.model.MismatchReason;
import org.openmrs.module.reconciliationapp.model.ReconciliationBillSummary;

/**
 * Turns Bill vs Insurance ETL diagnostics into user-facing reasons for a voucher total mismatch.
 */
final class MismatchExplainer {

	private static final String PREFIX = "reconciliationapp.mismatch.";
	/** Insurance ETL rounds per category/month while Bill ETL rounds per line. */
	private static final BigDecimal TOLERANCE = new BigDecimal("0.05");

	private MismatchExplainer() {
	}

	static List<MismatchReason> explain(ReconciliationBillSummary summary, ReconciliationMismatchDiagnostic diagnostic,
			Date etlStart) {
		List<MismatchReason> reasons = new ArrayList<MismatchReason>();
		reasons.add(new MismatchReason(PREFIX + "difference",
				amount(difference(summary.getBillTotal100(), summary.getInsuranceTotal100())),
				amount(difference(summary.getBillCoPayment(), summary.getInsuranceCoPayment())),
				amount(difference(summary.getBillRssb(), summary.getInsuranceRssb()))));
		int initialSize = reasons.size();
		if (diagnostic == null) {
			reasons.add(new MismatchReason(PREFIX + "unknown"));
			return reasons;
		}
		String etlStartLabel = etlStart != null ? new SimpleDateFormat("yyyy-MM-dd").format(etlStart) : "";
		BigDecimal beforeStart = diagnostic.getSourceTotalBeforeEtlStart();

		if (diagnostic.getBillLoadedAt() == null) {
			reasons.add(new MismatchReason(PREFIX + "notInBillEtl"));
		}
		if (diagnostic.getInsuranceId() == null) {
			reasons.add(new MismatchReason(PREFIX + "noInsurance"));
		} else if (diagnostic.getInsuranceRows() == 0) {
			if (positive(beforeStart) && !differs(beforeStart, diagnostic.getSourceTotal())) {
				reasons.add(new MismatchReason(PREFIX + "allBeforeEtlStart", etlStartLabel));
			} else {
				reasons.add(new MismatchReason(PREFIX + "notInInsuranceEtl"));
			}
		} else {
			if (positive(beforeStart)) {
				reasons.add(new MismatchReason(PREFIX + "partBeforeEtlStart", amount(beforeStart), etlStartLabel));
			}
		}

		if (diagnostic.getItemsWithoutQuantity() > 0) {
			reasons.add(new MismatchReason(PREFIX + "noQuantity", diagnostic.getItemsWithoutQuantity()));
		}

		if (differs(diagnostic.getSourceTotal(), summary.getBillTotal100())
				|| after(diagnostic.getSourceLastChange(), diagnostic.getBillLoadedAt())) {
			reasons.add(new MismatchReason(PREFIX + "billEtlStale", amount(diagnostic.getSourceTotal())));
		}
		if (diagnostic.getInsuranceRows() > 0) {
			BigDecimal expectedInsurance = diagnostic.getSourceTotal().subtract(beforeStart);
			boolean totalsOff = diagnostic.getItemsWithoutQuantity() == 0
					&& differs(expectedInsurance, diagnostic.getInsuranceTotalAllPeriods());
			if (totalsOff || after(diagnostic.getSourceLastChange(), diagnostic.getInsuranceLoadedAt())) {
				reasons.add(new MismatchReason(PREFIX + "insuranceEtlStale", amount(expectedInsurance)));
			}
			addRateReason(reasons, summary, diagnostic);
		}

		if (reasons.size() == initialSize) {
			reasons.add(new MismatchReason(PREFIX + "unknown"));
		}
		return reasons;
	}

	private static void addRateReason(List<MismatchReason> reasons, ReconciliationBillSummary summary,
			ReconciliationMismatchDiagnostic diagnostic) {
		if (positive(diagnostic.getInsuranceFlatFee())) {
			reasons.add(new MismatchReason(PREFIX + "flatFee", amount(diagnostic.getInsuranceFlatFee())));
			return;
		}
		BigDecimal billTotal = summary.getBillTotal100();
		if (!positive(billTotal) || diagnostic.getInsuranceRate() == null) {
			return;
		}
		BigDecimal billRate = summary.getBillRssb().multiply(BigDecimal.valueOf(100))
				.divide(billTotal, 2, RoundingMode.HALF_UP);
		BigDecimal insuranceRate = diagnostic.getInsuranceRate().setScale(2, RoundingMode.HALF_UP);
		if (billRate.subtract(insuranceRate).abs().compareTo(BigDecimal.ONE) >= 0) {
			reasons.add(new MismatchReason(PREFIX + "rateDiffers", plain(billRate), plain(insuranceRate)));
		}
	}

	private static BigDecimal difference(BigDecimal bill, BigDecimal insurance) {
		BigDecimal left = bill == null ? BigDecimal.ZERO : bill;
		BigDecimal right = insurance == null ? BigDecimal.ZERO : insurance;
		return left.subtract(right);
	}

	private static boolean differs(BigDecimal left, BigDecimal right) {
		return difference(left, right).abs().compareTo(TOLERANCE) > 0;
	}

	private static boolean positive(BigDecimal value) {
		return value != null && value.compareTo(TOLERANCE) > 0;
	}

	private static boolean after(Date changed, Date loaded) {
		return changed != null && loaded != null && changed.after(loaded);
	}

	private static String amount(BigDecimal value) {
		return value == null ? "0.00" : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
	}

	private static String plain(BigDecimal value) {
		return value.stripTrailingZeros().toPlainString();
	}
}
