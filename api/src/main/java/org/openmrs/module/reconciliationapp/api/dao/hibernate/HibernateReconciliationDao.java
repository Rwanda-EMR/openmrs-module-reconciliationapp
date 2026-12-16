package org.openmrs.module.reconciliationapp.api.dao.hibernate;

import java.util.List;

import org.hibernate.Criteria;
import org.hibernate.criterion.Order;
import org.hibernate.criterion.Restrictions;
import org.openmrs.api.db.hibernate.DbSession;
import org.openmrs.api.db.hibernate.DbSessionFactory;
import org.openmrs.module.reconciliationapp.api.dao.ReconciliationDao;
import org.openmrs.module.reconciliationapp.model.ReconciliationChecker;
import org.openmrs.module.reconciliationapp.model.ReconciliationGbComment;
import org.openmrs.module.reconciliationapp.model.ReconciliationItemAdjustment;

public class HibernateReconciliationDao implements ReconciliationDao {

	private DbSessionFactory sessionFactory;

	public void setSessionFactory(DbSessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<ReconciliationGbComment> getComments(Integer globalBillId, boolean includeVoided) {
		Criteria criteria = session().createCriteria(ReconciliationGbComment.class)
				.add(Restrictions.eq("globalBillId", globalBillId));
		if (!includeVoided) {
			criteria.add(Restrictions.eq("voided", false));
		}
		criteria.addOrder(Order.desc("dateCreated"));
		return criteria.list();
	}

	@Override
	public ReconciliationGbComment saveComment(ReconciliationGbComment comment) {
		session().saveOrUpdate(comment);
		return comment;
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<ReconciliationItemAdjustment> getAdjustments(Integer globalBillId, boolean includeVoided) {
		Criteria criteria = session().createCriteria(ReconciliationItemAdjustment.class)
				.add(Restrictions.eq("globalBillId", globalBillId));
		if (!includeVoided) {
			criteria.add(Restrictions.eq("voided", false));
		}
		criteria.addOrder(Order.desc("dateCreated"));
		return criteria.list();
	}

	@Override
	public ReconciliationItemAdjustment getAdjustment(Integer adjustmentId) {
		return adjustmentId == null ? null
				: (ReconciliationItemAdjustment) session().get(ReconciliationItemAdjustment.class, adjustmentId);
	}

	@Override
	public ReconciliationItemAdjustment getActiveAdjustmentForItem(Integer patientServiceBillId) {
		if (patientServiceBillId == null) {
			return null;
		}
		return (ReconciliationItemAdjustment) session().createCriteria(ReconciliationItemAdjustment.class)
				.add(Restrictions.eq("patientServiceBillId", patientServiceBillId))
				.add(Restrictions.eq("voided", false))
				.addOrder(Order.desc("dateCreated"))
				.setMaxResults(1)
				.uniqueResult();
	}

	@Override
	public ReconciliationItemAdjustment saveAdjustment(ReconciliationItemAdjustment adjustment) {
		session().saveOrUpdate(adjustment);
		return adjustment;
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<ReconciliationChecker> getCheckers(Integer userId, boolean includeVoided) {
		Criteria criteria = session().createCriteria(ReconciliationChecker.class);
		if (userId != null) {
			criteria.add(Restrictions.eq("userId", userId));
		}
		if (!includeVoided) {
			criteria.add(Restrictions.eq("voided", false));
		}
		criteria.addOrder(Order.asc("userId"));
		criteria.addOrder(Order.asc("insuranceId"));
		return criteria.list();
	}

	@Override
	public ReconciliationChecker getChecker(Integer userId, Integer insuranceId) {
		if (userId == null || insuranceId == null) {
			return null;
		}
		return (ReconciliationChecker) session().createCriteria(ReconciliationChecker.class)
				.add(Restrictions.eq("userId", userId))
				.add(Restrictions.eq("insuranceId", insuranceId))
				.uniqueResult();
	}

	@Override
	public ReconciliationChecker saveChecker(ReconciliationChecker checker) {
		session().saveOrUpdate(checker);
		return checker;
	}

	private DbSession session() {
		return sessionFactory.getCurrentSession();
	}
}
