
package com.skillsphere.dao;

import java.util.List;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

import com.skillsphere.model.Job;
import com.skillsphere.util.HibernateUtil;

public class JobDAO {

	private final SessionFactory factory = HibernateUtil.getSessionFactory();

	public List<Job> findOpenJobs(String search, String category, String location) {

		try (Session session = factory.openSession()) {

			StringBuilder hql = new StringBuilder("FROM Job j WHERE j.status = :status");

			if (search != null && !search.isBlank()) {
				hql.append(" AND (LOWER(j.title) LIKE :search" + " OR LOWER(j.description) LIKE :search"
						+ " OR LOWER(j.category) LIKE :search)");
			}

			if (category != null && !category.isBlank()) {
				hql.append(" AND LOWER(j.category) = :category");
			}

			if (location != null && !location.isBlank()) {
				hql.append(" AND LOWER(j.location) LIKE :location");
			}

			hql.append(" ORDER BY j.createdAt DESC, j.jobId DESC");

			var query = session.createQuery(hql.toString(), Job.class);
			query.setParameter("status", "OPEN");

			if (search != null && !search.isBlank()) {
				query.setParameter("search", "%" + search.trim().toLowerCase() + "%");
			}

			if (category != null && !category.isBlank()) {
				query.setParameter("category", category.trim().toLowerCase());
			}

			if (location != null && !location.isBlank()) {
				query.setParameter("location", "%" + location.trim().toLowerCase() + "%");
			}

			return query.getResultList();
		}
	}

	public Job findOpenJobById(Integer jobId) {
		try (Session session = factory.openSession()) {
			Job job = session.get(Job.class, jobId);

			if (job != null && "OPEN".equalsIgnoreCase(job.getStatus())) {
				return job;
			}

			return null;
		}
	}
}
