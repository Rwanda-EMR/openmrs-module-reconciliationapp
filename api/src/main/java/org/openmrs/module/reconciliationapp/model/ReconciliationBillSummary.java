package org.openmrs.module.reconciliationapp.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ReconciliationBillSummary {

	private Integer globalBillId;
	private Integer admissionId;
	private String voucherId;
	private String patientIdentifier;
	private String patientNames;
	private String patientNid;
	private String insuranceName;
	private Date admissionDate;
	private Date dischargeDate;
	private int itemCount;
	private BigDecimal billTotal100 = BigDecimal.ZERO;
	private BigDecimal billCoPayment = BigDecimal.ZERO;
	private BigDecimal billRssb = BigDecimal.ZERO;
	private BigDecimal insuranceTotal100;
	private BigDecimal insuranceCoPayment;
	private BigDecimal insuranceRssb;
	private Boolean recoveryLocked = Boolean.FALSE;
	private List<MismatchReason> mismatchReasons = new ArrayList<MismatchReason>();

	public List<MismatchReason> getMismatchReasons() {
		return mismatchReasons;
	}

	public void setMismatchReasons(List<MismatchReason> mismatchReasons) {
		this.mismatchReasons = mismatchReasons == null ? new ArrayList<MismatchReason>() : mismatchReasons;
	}

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	public Integer getAdmissionId() {
		return admissionId;
	}

	public void setAdmissionId(Integer admissionId) {
		this.admissionId = admissionId;
	}

	public String getVoucherId() {
		return voucherId;
	}

	public void setVoucherId(String voucherId) {
		this.voucherId = voucherId;
	}

	public String getPatientIdentifier() {
		return patientIdentifier;
	}

	public void setPatientIdentifier(String patientIdentifier) {
		this.patientIdentifier = patientIdentifier;
	}

	public String getPatientNames() {
		return patientNames;
	}

	public void setPatientNames(String patientNames) {
		this.patientNames = patientNames;
	}

	public String getPatientNid() {
		return patientNid;
	}

	public void setPatientNid(String patientNid) {
		this.patientNid = patientNid;
	}

	public String getInsuranceName() {
		return insuranceName;
	}

	public void setInsuranceName(String insuranceName) {
		this.insuranceName = insuranceName;
	}

	public Date getAdmissionDate() {
		return admissionDate;
	}

	public void setAdmissionDate(Date admissionDate) {
		this.admissionDate = admissionDate;
	}

	public Date getDischargeDate() {
		return dischargeDate;
	}

	public void setDischargeDate(Date dischargeDate) {
		this.dischargeDate = dischargeDate;
	}

	public int getItemCount() {
		return itemCount;
	}

	public void setItemCount(int itemCount) {
		this.itemCount = itemCount;
	}

	/** @deprecated use {@link #getBillTotal100()} */
	public BigDecimal getTotalInvoice() {
		return billTotal100;
	}

	/** @deprecated use {@link #setBillTotal100(BigDecimal)} */
	public void setTotalInvoice(BigDecimal totalInvoice) {
		this.billTotal100 = totalInvoice == null ? BigDecimal.ZERO : totalInvoice;
	}

	public BigDecimal getBillTotal100() {
		return billTotal100;
	}

	public void setBillTotal100(BigDecimal billTotal100) {
		this.billTotal100 = billTotal100 == null ? BigDecimal.ZERO : billTotal100;
	}

	public BigDecimal getBillCoPayment() {
		return billCoPayment;
	}

	public void setBillCoPayment(BigDecimal billCoPayment) {
		this.billCoPayment = billCoPayment == null ? BigDecimal.ZERO : billCoPayment;
	}

	public BigDecimal getBillRssb() {
		return billRssb;
	}

	public void setBillRssb(BigDecimal billRssb) {
		this.billRssb = billRssb == null ? BigDecimal.ZERO : billRssb;
	}

	public BigDecimal getInsuranceTotal100() {
		return insuranceTotal100;
	}

	public void setInsuranceTotal100(BigDecimal insuranceTotal100) {
		this.insuranceTotal100 = insuranceTotal100;
	}

	public BigDecimal getInsuranceCoPayment() {
		return insuranceCoPayment;
	}

	public void setInsuranceCoPayment(BigDecimal insuranceCoPayment) {
		this.insuranceCoPayment = insuranceCoPayment;
	}

	public BigDecimal getInsuranceRssb() {
		return insuranceRssb;
	}

	public void setInsuranceRssb(BigDecimal insuranceRssb) {
		this.insuranceRssb = insuranceRssb;
	}

	public Boolean getRecoveryLocked() {
		return recoveryLocked;
	}

	public void setRecoveryLocked(Boolean recoveryLocked) {
		this.recoveryLocked = recoveryLocked;
	}

	public boolean isAmountsMismatch() {
		return !sameAmount(billTotal100, insuranceTotal100)
				|| !sameAmount(billCoPayment, insuranceCoPayment)
				|| !sameAmount(billRssb, insuranceRssb);
	}

	private static boolean sameAmount(BigDecimal left, BigDecimal right) {
		if (left == null && right == null) {
			return true;
		}
		if (left == null || right == null) {
			return false;
		}
		return left.compareTo(right) == 0;
	}
}
