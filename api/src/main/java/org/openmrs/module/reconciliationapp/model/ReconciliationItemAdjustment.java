package org.openmrs.module.reconciliationapp.model;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;

import org.openmrs.BaseOpenmrsData;

@Entity(name = "ReconciliationappItemAdjustment")
@Table(name = "reconciliation_item_adjustment")
public class ReconciliationItemAdjustment extends BaseOpenmrsData {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	@Column(name = "reconciliation_item_adjustment_id")
	private Integer adjustmentId;

	@Column(name = "global_bill_id", nullable = false)
	private Integer globalBillId;

	@Column(name = "patient_service_bill_id", nullable = false)
	private Integer patientServiceBillId;

	@Column(name = "status", nullable = false, length = 32)
	private String status;

	@Column(name = "adjusted_amount", precision = 19, scale = 2)
	private BigDecimal adjustedAmount;

	@Lob
	@Column(name = "comment")
	private String comment;

	@Override
	public Integer getId() {
		return adjustmentId;
	}

	@Override
	public void setId(Integer id) {
		this.adjustmentId = id;
	}

	public Integer getAdjustmentId() {
		return adjustmentId;
	}

	public void setAdjustmentId(Integer adjustmentId) {
		this.adjustmentId = adjustmentId;
	}

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	public Integer getPatientServiceBillId() {
		return patientServiceBillId;
	}

	public void setPatientServiceBillId(Integer patientServiceBillId) {
		this.patientServiceBillId = patientServiceBillId;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public BigDecimal getAdjustedAmount() {
		return adjustedAmount;
	}

	public void setAdjustedAmount(BigDecimal adjustedAmount) {
		this.adjustedAmount = adjustedAmount;
	}

	public String getComment() {
		return comment;
	}

	public void setComment(String comment) {
		this.comment = comment;
	}
}
