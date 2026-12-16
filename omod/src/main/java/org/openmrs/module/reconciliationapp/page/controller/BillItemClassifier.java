package org.openmrs.module.reconciliationapp.page.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.openmrs.module.mohbilling.businesslogic.BillAmountUtil;
import org.openmrs.module.mohbilling.model.BillableService;
import org.openmrs.module.mohbilling.model.GlobalBill;
import org.openmrs.module.mohbilling.model.HopService;
import org.openmrs.module.mohbilling.model.InsuranceRate;
import org.openmrs.module.mohbilling.model.PatientServiceBill;
import org.openmrs.module.reconciliationapp.api.InsuranceCategoryServiceIds;

/**
 * Groups global-bill lines with the same category rules as
 * {@code InsuranceReportEtlSql.reportCategorySql}.
 */
public final class BillItemClassifier {

	static final String NOT_REPORTED_KEY = "reconciliationapp.category.notReported";

	static final String TOTAL_KEY = "reconciliationapp.globalBill.categoryTotal";

	private static final String[] ORDER = {
			"CONSULTATION",
			"LABORATOIRE",
			"HOSPITALISATION",
			"FORMALITES ADMINISTRATIVES",
			"AMBULANCE",
			"CONSOMMABLES",
			"MEDICAMENTS",
			"OXYGENOTHERAPIE",
			"AUTRES",
			"IMAGING",
			"PROCEDURES"
	};

	private static final Map<String, String> MESSAGE_KEYS = messageKeys();

	private static final Map<String, String> ALIASES = aliases();

	private BillItemClassifier() {
	}

	static List<GlobalBillItemRow> rows(List<PatientServiceBill> items, InsuranceCategoryServiceIds serviceIds,
			GlobalBill globalBill) {
		Map<String, List<PatientServiceBill>> byCategory = new LinkedHashMap<String, List<PatientServiceBill>>();
		for (String category : ORDER) {
			byCategory.put(category, new ArrayList<PatientServiceBill>());
		}
		List<PatientServiceBill> reported = new ArrayList<PatientServiceBill>();
		List<PatientServiceBill> excluded = new ArrayList<PatientServiceBill>();
		if (items != null) {
			for (PatientServiceBill item : items) {
				if (item == null) {
					continue;
				}
				if (isDcp(item)) {
					excluded.add(item);
				}
				else {
					String category = classify(item, serviceIds);
					byCategory.get(category).add(item);
					reported.add(item);
				}
			}
		}
		Map<PatientServiceBill, Share> shares = shares(reported, excluded, rateOnBill(globalBill));
		List<GlobalBillItemRow> rows = new ArrayList<GlobalBillItemRow>();
		Share reportedTotal = Share.zero();
		boolean anyReported = false;
		for (String category : ORDER) {
			List<PatientServiceBill> lines = byCategory.get(category);
			if (lines.isEmpty()) {
				continue;
			}
			anyReported = true;
			Share subtotal = Share.zero();
			List<GlobalBillItemRow> lineRows = new ArrayList<GlobalBillItemRow>();
			for (PatientServiceBill line : lines) {
				Share share = shares.get(line);
				subtotal = subtotal.add(share);
				lineRows.add(GlobalBillItemRow.item(line, share));
			}
			reportedTotal = reportedTotal.add(subtotal);
			rows.add(GlobalBillItemRow.category(MESSAGE_KEYS.get(category), subtotal));
			rows.addAll(lineRows);
		}
		if (anyReported) {
			rows.add(GlobalBillItemRow.total(TOTAL_KEY, reportedTotal));
		}
		if (!excluded.isEmpty()) {
			rows.add(GlobalBillItemRow.excluded(NOT_REPORTED_KEY));
			for (PatientServiceBill line : excluded) {
				rows.add(GlobalBillItemRow.item(line, shares.get(line)));
			}
		}
		return rows;
	}

	/**
	 * Same split as the Insurance Report: a flat fee is the patient's payment for the
	 * whole bill and the insurer pays the rest; otherwise the insurer pays the rate
	 * percent and the patient pays the remainder. Line shares sum to each category
	 * and to the total.
	 */
	private static Map<PatientServiceBill, Share> shares(List<PatientServiceBill> reported,
			List<PatientServiceBill> excluded, InsuranceRate rate) {
		Map<PatientServiceBill, Share> shares = new IdentityHashMap<PatientServiceBill, Share>();
		BigDecimal flatFee = rate == null ? null : rate.getFlatFee();
		Float ratePercent = rate == null ? null : rate.getRate();
		if (flatFee != null && flatFee.compareTo(BigDecimal.ZERO) > 0) {
			allocateFlatFee(reported, flatFee, shares);
			for (PatientServiceBill line : excluded) {
				BigDecimal amount = lineAmount(line);
				shares.put(line, new Share(amount, BillAmountUtil.money(BigDecimal.ZERO), amount));
			}
			return shares;
		}
		for (PatientServiceBill line : reported) {
			shares.put(line, percentageShare(lineAmount(line), ratePercent));
		}
		for (PatientServiceBill line : excluded) {
			shares.put(line, percentageShare(lineAmount(line), ratePercent));
		}
		return shares;
	}

	private static void allocateFlatFee(List<PatientServiceBill> lines, BigDecimal flatFee,
			Map<PatientServiceBill, Share> shares) {
		List<BigDecimal> amounts = new ArrayList<BigDecimal>();
		BigDecimal total = BillAmountUtil.money(BigDecimal.ZERO);
		for (PatientServiceBill line : lines) {
			BigDecimal amount = lineAmount(line);
			amounts.add(amount);
			total = total.add(amount);
		}
		total = BillAmountUtil.money(total);
		BigDecimal patientPool = BillAmountUtil.money(flatFee);
		if (patientPool.compareTo(total) > 0) {
			patientPool = total;
		}
		BigDecimal remaining = patientPool;
		for (int i = 0; i < lines.size(); i++) {
			BigDecimal amount = amounts.get(i);
			BigDecimal patient;
			if (i == lines.size() - 1) {
				patient = remaining;
			}
			else if (total.signum() == 0) {
				patient = BillAmountUtil.money(BigDecimal.ZERO);
			}
			else {
				patient = amount.multiply(patientPool).divide(total, 2, RoundingMode.HALF_UP);
				if (patient.compareTo(remaining) > 0) {
					patient = remaining;
				}
				remaining = remaining.subtract(patient);
			}
			if (patient.compareTo(amount) > 0) {
				patient = amount;
			}
			if (patient.signum() < 0) {
				patient = BillAmountUtil.money(BigDecimal.ZERO);
			}
			BigDecimal insurance = BillAmountUtil.money(amount.subtract(patient));
			shares.put(lines.get(i), new Share(amount, insurance, patient));
		}
	}

	private static Share percentageShare(BigDecimal amount, Float ratePercent) {
		BigDecimal insurance = wholeFrancShare(amount, ratePercent);
		BigDecimal patient = amount.subtract(insurance);
		return new Share(amount, insurance, patient);
	}

	private static BigDecimal wholeFrancShare(BigDecimal amount, Float ratePercent) {
		if (amount == null || ratePercent == null || ratePercent.floatValue() == 0f) {
			return BigDecimal.ZERO.setScale(0, RoundingMode.HALF_UP);
		}
		return amount.multiply(BigDecimal.valueOf(ratePercent.doubleValue()))
				.divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
	}

	private static InsuranceRate rateOnBill(GlobalBill globalBill) {
		if (globalBill == null || globalBill.getInsurance() == null) {
			return null;
		}
		Date asOf = globalBill.getClosingDate() != null ? globalBill.getClosingDate() : new Date();
		try {
			InsuranceRate rate = globalBill.getInsurance().getRateOnDate(asOf);
			if (rate == null) {
				rate = globalBill.getInsurance().getCurrentRate();
			}
			return rate;
		}
		catch (RuntimeException ex) {
			return null;
		}
	}

	private static boolean isDcp(PatientServiceBill item) {
		return item.getItemType() != null && item.getItemType().intValue() == 2;
	}

	private static String classify(PatientServiceBill item, InsuranceCategoryServiceIds serviceIds) {
		HopService hopService = item.getHopService();
		Integer serviceId = hopService == null ? null : hopService.getServiceId();
		if (serviceIds != null && serviceIds.isImaging(serviceId)) {
			return "IMAGING";
		}
		if (serviceIds != null && serviceIds.isProcedure(serviceId)) {
			return "PROCEDURES";
		}
		String alias = ALIASES.get(categoryName(item));
		return alias == null ? "AUTRES" : alias;
	}

	/**
	 * Same precedence as {@code COALESCE(hs.name, sc.name, fsp.category, 'AUTRES')}:
	 * a non-null hop-service name wins even when it is blank.
	 */
	private static String categoryName(PatientServiceBill item) {
		HopService hopService = item.getHopService();
		String name = hopService == null ? null : hopService.getName();
		if (name == null) {
			BillableService service = item.getService();
			if (service != null && service.getServiceCategory() != null) {
				name = service.getServiceCategory().getName();
			}
			if (name == null && service != null && service.getFacilityServicePrice() != null) {
				name = service.getFacilityServicePrice().getCategory();
			}
		}
		if (name == null) {
			name = "AUTRES";
		}
		return name.trim().toUpperCase(Locale.ENGLISH);
	}

	private static BigDecimal lineAmount(PatientServiceBill item) {
		BigDecimal unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO;
		BigDecimal quantity = item.getQuantity() != null ? item.getQuantity() : BigDecimal.ZERO;
		return unitPrice.multiply(quantity).setScale(0, RoundingMode.HALF_UP);
	}

	private static String money(BigDecimal value) {
		BigDecimal amount = value != null ? value : BigDecimal.ZERO;
		return amount.stripTrailingZeros().toPlainString();
	}

	private static Map<String, String> messageKeys() {
		Map<String, String> keys = new HashMap<String, String>();
		keys.put("CONSULTATION", "reconciliationapp.category.CONSULTATION");
		keys.put("LABORATOIRE", "reconciliationapp.category.LABORATOIRE");
		keys.put("HOSPITALISATION", "reconciliationapp.category.HOSPITALISATION");
		keys.put("FORMALITES ADMINISTRATIVES", "reconciliationapp.category.FORMALITES_ADMINISTRATIVES");
		keys.put("AMBULANCE", "reconciliationapp.category.AMBULANCE");
		keys.put("CONSOMMABLES", "reconciliationapp.category.CONSOMMABLES");
		keys.put("MEDICAMENTS", "reconciliationapp.category.MEDICAMENTS");
		keys.put("OXYGENOTHERAPIE", "reconciliationapp.category.OXYGENOTHERAPIE");
		keys.put("AUTRES", "reconciliationapp.category.AUTRES");
		keys.put("IMAGING", "reconciliationapp.category.IMAGING");
		keys.put("PROCEDURES", "reconciliationapp.category.PROCEDURES");
		return keys;
	}

	private static Map<String, String> aliases() {
		Map<String, String> map = new HashMap<String, String>();
		alias(map, "MEDICAMENTS", "MEDICAMENTS", "MEDICAMENT", "MEDIC", "PHARMACY");
		alias(map, "CONSULTATION", "CONSULTATION", "CONSULT");
		alias(map, "HOSPITALISATION", "HOSPITALISATION", "HOSPITAL", "HOSPITALIZATION");
		alias(map, "LABORATOIRE", "LABORATOIRE", "LABO", "LABORATORY");
		alias(map, "CONSOMMABLES", "CONSOMMABLES", "CONSOM");
		alias(map, "AMBULANCE", "AMBULANCE");
		alias(map, "OXYGENOTHERAPIE", "OXYGENOTHERAPIE", "OXYGENO");
		alias(map, "FORMALITES ADMINISTRATIVES", "FORMALITES ADMINISTRATIVES", "ADMINISTRATION");
		return map;
	}

	private static void alias(Map<String, String> map, String category, String... names) {
		for (String name : names) {
			map.put(name, category);
		}
	}

	public static final class GlobalBillItemRow {

		private final String rowClass;

		private final String messageKey;

		private final String amountText;

		private final String insuranceDueText;

		private final String patientDueText;

		private final PatientServiceBill item;

		private GlobalBillItemRow(String rowClass, String messageKey, Share share, PatientServiceBill item) {
			this.rowClass = rowClass;
			this.messageKey = messageKey;
			this.amountText = share == null ? null : money(share.amount);
			this.insuranceDueText = share == null ? null : money(share.insurance);
			this.patientDueText = share == null ? null : money(share.patient);
			this.item = item;
		}

		static GlobalBillItemRow category(String messageKey, Share share) {
			return new GlobalBillItemRow("recon-category", messageKey, share, null);
		}

		static GlobalBillItemRow total(String messageKey, Share share) {
			return new GlobalBillItemRow("recon-category-total", messageKey, share, null);
		}

		static GlobalBillItemRow excluded(String messageKey) {
			return new GlobalBillItemRow("recon-category-excluded", messageKey, null, null);
		}

		static GlobalBillItemRow item(PatientServiceBill item, Share share) {
			return new GlobalBillItemRow(null, null, share, item);
		}

		public String getRowClass() {
			return rowClass;
		}

		public String getMessageKey() {
			return messageKey;
		}

		public String getAmountText() {
			return amountText;
		}

		public String getInsuranceDueText() {
			return insuranceDueText;
		}

		public String getPatientDueText() {
			return patientDueText;
		}

		public PatientServiceBill getItem() {
			return item;
		}
	}

	private static final class Share {

		private final BigDecimal amount;

		private final BigDecimal insurance;

		private final BigDecimal patient;

		private Share(BigDecimal amount, BigDecimal insurance, BigDecimal patient) {
			this.amount = amount;
			this.insurance = insurance;
			this.patient = patient;
		}

		private static Share zero() {
			BigDecimal zero = BillAmountUtil.money(BigDecimal.ZERO);
			return new Share(zero, zero, zero);
		}

		private Share add(Share other) {
			return new Share(amount.add(other.amount), insurance.add(other.insurance), patient.add(other.patient));
		}
	}
}
