package org.openmrs.module.reconciliationapp.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;

import org.openmrs.BaseOpenmrsData;

@Entity(name = "ReconciliationappGbComment")
@Table(name = "reconciliation_gb_comment")
public class ReconciliationGbComment extends BaseOpenmrsData {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	@Column(name = "reconciliation_gb_comment_id")
	private Integer commentId;

	@Column(name = "global_bill_id", nullable = false)
	private Integer globalBillId;

	@Lob
	@Column(name = "comment", nullable = false)
	private String comment;

	@Override
	public Integer getId() {
		return commentId;
	}

	@Override
	public void setId(Integer id) {
		this.commentId = id;
	}

	public Integer getCommentId() {
		return commentId;
	}

	public void setCommentId(Integer commentId) {
		this.commentId = commentId;
	}

	public Integer getGlobalBillId() {
		return globalBillId;
	}

	public void setGlobalBillId(Integer globalBillId) {
		this.globalBillId = globalBillId;
	}

	public String getComment() {
		return comment;
	}

	public void setComment(String comment) {
		this.comment = comment;
	}
}
