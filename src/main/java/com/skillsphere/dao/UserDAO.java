
package com.skillsphere.dao;

import com.skillsphere.model.User;
import com.skillsphere.util.HibernateUtil;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.Locale;

public class UserDAO {

	/**
	 * Registers a new customer or freelancer.
	 */
	public boolean registerUser(User user) {

		if (user == null) {
			System.err.println("DAO: Cannot save a null user.");
			return false;
		}

		Transaction transaction = null;

		try (Session session = HibernateUtil.getSessionFactory().openSession()) {

			transaction = session.beginTransaction();

			// Normalize email before saving.
			if (user.getEmail() != null) {
				user.setEmail(user.getEmail().trim().toLowerCase(Locale.ROOT));
			}

			System.out.println("DAO: Saving user to MySQL...");
			System.out.println("DAO: Email = " + user.getEmail());
			System.out.println("DAO: Role = " + user.getRole());

			session.persist(user);
			session.flush();
			transaction.commit();

			System.out.println("DAO: Registration successful.");
			System.out.println("DAO: User ID = " + user.getUserId());

			return true;

		} catch (Exception e) {

			if (transaction != null && transaction.isActive()) {
				try {
					transaction.rollback();
				} catch (Exception rollbackError) {
					System.err.println("DAO: Transaction rollback failed.");
					rollbackError.printStackTrace();
				}
			}

			System.err.println("DAO: Registration failed.");
			e.printStackTrace();

			return false;
		}
	}

	/**
	 * Finds a user by email, ignoring letter case.
	 */
	public User findByEmail(String email) {

		if (email == null || email.trim().isEmpty()) {
			return null;
		}

		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

		try (Session session = HibernateUtil.getSessionFactory().openSession()) {

			return session.createQuery("FROM User u WHERE LOWER(u.email) = :email", User.class)
					.setParameter("email", normalizedEmail).uniqueResult();

		} catch (Exception e) {

			System.err.println("DAO: Error while looking up user by email.");
			e.printStackTrace();

			throw new RuntimeException("Email lookup failed.", e);
		}
	}

	/**
	 * Finds a user by primary key.
	 */
	public User findById(Integer userId) {

		if (userId == null) {
			return null;
		}

		try (Session session = HibernateUtil.getSessionFactory().openSession()) {

			return session.get(User.class, userId);

		} catch (Exception e) {

			System.err.println("DAO: Failed to find user by ID.");
			e.printStackTrace();

			throw new RuntimeException("Unable to find user.", e);
		}
	}
}
