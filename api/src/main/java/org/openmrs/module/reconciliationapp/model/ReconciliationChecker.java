package org.openmrs.module.reconciliationapp.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import org.openmrs.BaseOpenmrsData;

@Entity(name = "ReconciliationappChecker")
@Table(name = "rc_checkers")
public class ReconciliationChecker extends BaseOpenmrsData {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	@Column(name = "rc_checker_id")
	private Integer checkerId;

	@Column(name = "user_id", nullable = false)
	private Integer userId;

	@Column(name = "insurance_id", nullable = false)
	private Integer insuranceId;

	@Override
	public Integer getId() {
		return checkerId;
	}

	@Override
	public void setId(Integer id) {
		this.checkerId = id;
	}

	public Integer getCheckerId() {
		return checkerId;
	}

	public void setCheckerId(Integer checkerId) {
		this.checkerId = checkerId;
	}

	public Integer getUserId() {
		return userId;
	}

	public void setUserId(Integer userId) {
		this.userId = userId;
	}

	public Integer getInsuranceId() {
		return insuranceId;
	}

	public void setInsuranceId(Integer insuranceId) {
		this.insuranceId = insuranceId;
	}
}
