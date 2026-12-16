
package com.skillsphere.dao;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import com.skillsphere.model.JobApplication;
import com.skillsphere.util.HibernateUtil;

public class JobApplicationDAO {

	private final SessionFactory factory = HibernateUtil.getSessionFactory();

	public boolean hasApplied(Integer jobId, Integer freelancerId) {
		try (Session session = factory.openSession()) {

			Long count = session
					.createQuery("SELECT COUNT(a) FROM JobApplication a " + "WHERE a.jobId = :jobId "
							+ "AND a.freelancerId = :freelancerId", Long.class)
					.setParameter("jobId", jobId).setParameter("freelancerId", freelancerId).getSingleResult();

			return count > 0;
		}
	}

	public boolean apply(Integer jobId, Integer freelancerId) {
		Transaction transaction = null;

		try (Session session = factory.openSession()) {

			transaction = session.beginTransaction();

			JobApplication application = new JobApplication();
			application.setJobId(jobId);
			application.setFreelancerId(freelancerId);
			application.setStatus("PENDING");

			session.persist(application);
			transaction.commit();

			return true;

		} catch (Exception e) {

			if (transaction != null && transaction.isActive()) {
				transaction.rollback();
			}

			// A duplicate application is rejected by the database constraint.
			return false;
		}
	}
}
