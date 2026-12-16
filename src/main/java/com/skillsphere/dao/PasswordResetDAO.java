
package com.skillsphere.dao;

import java.time.LocalDateTime;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.skillsphere.model.PasswordResetToken;
import com.skillsphere.util.HibernateUtil;

public class PasswordResetDAO {

	public void invalidateUnusedTokens(Integer userId) {
		try (Session session = HibernateUtil.getSessionFactory().openSession()) {

			Transaction tx = session.beginTransaction();

			try {
				session.createMutationQuery("UPDATE PasswordResetToken t " + "SET t.used = true "
						+ "WHERE t.userId = :userId AND t.used = false").setParameter("userId", userId).executeUpdate();

				tx.commit();
			} catch (RuntimeException e) {
				if (tx.isActive())
					tx.rollback();
				throw e;
			}
		}
	}

	public void save(PasswordResetToken token) {
		try (Session session = HibernateUtil.getSessionFactory().openSession()) {

			Transaction tx = session.beginTransaction();

			try {
				session.persist(token);
				tx.commit();
			} catch (RuntimeException e) {
				if (tx.isActive())
					tx.rollback();
				throw e;
			}
		}
	}

	public PasswordResetToken findValidToken(String hash) {
		try (Session session = HibernateUtil.getSessionFactory().openSession()) {

			return session
					.createQuery("FROM PasswordResetToken t " + "WHERE t.tokenHash = :hash " + "AND t.used = false "
							+ "AND t.expiresAt > :now", PasswordResetToken.class)
					.setParameter("hash", hash).setParameter("now", LocalDateTime.now()).uniqueResult();
		}
	}

	/**
	 * Atomically changes the password and consumes the token. The token is checked
	 * again inside the transaction.
	 */

	public boolean resetPassword(String hash, String newPasswordHash) {

		try (Session session = HibernateUtil.getSessionFactory().openSession()) {

			Transaction tx = session.beginTransaction();

			try {
				LocalDateTime now = LocalDateTime.now();

				// Consume the token only if it is still valid and unused.
				int consumed = session
						.createMutationQuery("UPDATE PasswordResetToken t " + "SET t.used = true "
								+ "WHERE t.tokenHash = :hash " + "AND t.used = false " + "AND t.expiresAt > :now")
						.setParameter("hash", hash).setParameter("now", now).executeUpdate();

				if (consumed != 1) {
					tx.rollback();
					return false;
				}

				// Find the user associated with the consumed token.
				PasswordResetToken token = session
						.createQuery("FROM PasswordResetToken t " + "WHERE t.tokenHash = :hash",
								PasswordResetToken.class)
						.setParameter("hash", hash).uniqueResult();

				if (token == null) {
					tx.rollback();
					return false;
				}

				int updated = session
						.createMutationQuery(
								"UPDATE User u " + "SET u.password = :password " + "WHERE u.userId = :userId")
						.setParameter("password", newPasswordHash).setParameter("userId", token.getUserId())
						.executeUpdate();

				if (updated != 1) {
					tx.rollback();
					return false;
				}

				tx.commit();
				return true;

			} catch (RuntimeException e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}
}
