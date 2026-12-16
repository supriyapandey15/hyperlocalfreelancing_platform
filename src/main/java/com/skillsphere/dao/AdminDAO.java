
package com.skillsphere.dao;

import java.util.Locale;

import org.hibernate.Session;

import com.skillsphere.util.HibernateUtil;

public class AdminDAO {

    
    public Object[] findByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }

        String normalizedUsername =
                username.trim().toLowerCase(Locale.ROOT);

        String sql =
                "SELECT admin_id, username, full_name, email, password " +
                "FROM admins WHERE LOWER(username) = :username";

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            Object result = session.createNativeQuery(sql)
                    .setParameter("username", normalizedUsername)
                    .uniqueResult();

            if (result == null) {
                return null;
            }

            if (!(result instanceof Object[])) {
                throw new IllegalStateException(
                        "Unexpected result from admins table.");
            }

            Object[] admin = (Object[]) result;

            if (admin.length < 5
                    || admin[0] == null
                    || admin[1] == null
                    || admin[2] == null
                    || admin[3] == null
                    || admin[4] == null) {
                throw new IllegalStateException(
                        "Administrator record is incomplete.");
            }

            return admin;

        } catch (Exception e) {
            throw new RuntimeException(
                    "Unable to retrieve administrator by username.", e);
        }
    }

    /**
     * Keep this method if existing code still logs in by email.
     * Result order: [admin_id, full_name, email, password]
     */
    public Object[] findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        String sql =
                "SELECT admin_id, full_name, email, password " +
                "FROM admins WHERE LOWER(email) = :email";

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            Object result = session.createNativeQuery(sql)
                    .setParameter("email", normalizedEmail)
                    .uniqueResult();

            if (result == null) {
                return null;
            }

            if (!(result instanceof Object[])) {
                throw new IllegalStateException(
                        "Unexpected result from admins table.");
            }

            Object[] admin = (Object[]) result;

            if (admin.length < 4
                    || admin[0] == null
                    || admin[1] == null
                    || admin[2] == null
                    || admin[3] == null) {
                throw new IllegalStateException(
                        "Administrator record is incomplete.");
            }

            return admin;

        } catch (Exception e) {
            throw new RuntimeException(
                    "Unable to retrieve administrator by email.", e);
        }
    }
}
