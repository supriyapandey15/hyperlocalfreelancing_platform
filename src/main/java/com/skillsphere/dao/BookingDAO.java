
package com.skillsphere.dao;

import java.util.List;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.skillsphere.model.Booking;
import com.skillsphere.util.HibernateUtil;

public class BookingDAO {

	public Booking save(Booking booking) {
		Transaction transaction = null;

		try (Session session = HibernateUtil.getSessionFactory().openSession()) {
			transaction = session.beginTransaction();

			session.persist(booking);

			transaction.commit();
			return booking;

		} catch (Exception e) {
			if (transaction != null && transaction.isActive()) {
				transaction.rollback();
			}
			e.printStackTrace();
			throw new RuntimeException("Failed to save booking.", e);
		}
	}

	public List<Booking> findByCustomerId(Integer customerId) {
		try (Session session = HibernateUtil.getSessionFactory().openSession()) {
			return session.createQuery("FROM Booking b WHERE b.customerId = :customerId " + "ORDER BY b.createdAt DESC",
					Booking.class).setParameter("customerId", customerId).getResultList();
		}
	}

	public List<Booking> findByFreelancerId(Integer freelancerId) {
		try (Session session = HibernateUtil.getSessionFactory().openSession()) {
			return session
					.createQuery("FROM Booking b WHERE b.freelancerId = :freelancerId " + "ORDER BY b.createdAt DESC",
							Booking.class)
					.setParameter("freelancerId", freelancerId).getResultList();
		}
	}

	public Booking findById(Integer bookingId) {
		try (Session session = HibernateUtil.getSessionFactory().openSession()) {
			return session.get(Booking.class, bookingId);
		}
	}

	public boolean updateStatus(Integer bookingId, Integer freelancerId, String newStatus) {

		Transaction transaction = null;

		try (Session session = HibernateUtil.getSessionFactory().openSession()) {
			transaction = session.beginTransaction();

			String expectedStatus;

			if ("ACCEPTED".equals(newStatus) || "REJECTED".equals(newStatus)) {
				expectedStatus = "PENDING";
			} else if ("COMPLETED".equals(newStatus)) {
				expectedStatus = "ACCEPTED";
			} else {
				transaction.rollback();
				return false;
			}

			int updated = session
					.createMutationQuery(
							"UPDATE Booking b SET b.status = :newStatus " + "WHERE b.bookingId = :bookingId "
									+ "AND b.freelancerId = :freelancerId " + "AND b.status = :expectedStatus")
					.setParameter("newStatus", newStatus).setParameter("bookingId", bookingId)
					.setParameter("freelancerId", freelancerId).setParameter("expectedStatus", expectedStatus)
					.executeUpdate();

			transaction.commit();

			return updated > 0;

		} catch (Exception e) {
			if (transaction != null && transaction.isActive()) {
				transaction.rollback();
			}

			e.printStackTrace();
			throw new RuntimeException("Failed to update booking status.", e);
		}
	}

	public boolean cancelByCustomer(Integer bookingId, Integer customerId) {

		Transaction transaction = null;

		try (Session session = HibernateUtil.getSessionFactory().openSession()) {
			transaction = session.beginTransaction();

			int updated = session
					.createMutationQuery(
							"UPDATE Booking b SET b.status = 'CANCELLED' " + "WHERE b.bookingId = :bookingId "
									+ "AND b.customerId = :customerId " + "AND b.status = 'PENDING'")
					.setParameter("bookingId", bookingId).setParameter("customerId", customerId).executeUpdate();

			transaction.commit();
			return updated > 0;

		} catch (Exception e) {
			if (transaction != null && transaction.isActive()) {
				transaction.rollback();
			}
			e.printStackTrace();
			throw new RuntimeException("Failed to cancel booking.", e);
		}
	}
}
