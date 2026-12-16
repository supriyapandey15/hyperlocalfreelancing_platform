package com.skillsphere.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.skillsphere.util.HibernateUtil;

public class NotificationDAO {

    public void create(Integer userId, Integer bookingId,
                       String title, String message, String type) {

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();

            try {
                session.doWork(connection -> {
                    String sql = "INSERT INTO notifications " +
                        "(user_id, booking_id, title, message, notification_type) " +
                        "VALUES (?, ?, ?, ?, ?)";

                    try (PreparedStatement ps = connection.prepareStatement(sql)) {
                        ps.setInt(1, userId);

                        if (bookingId == null) {
                            ps.setNull(2, java.sql.Types.INTEGER);
                        } else {
                            ps.setInt(2, bookingId);
                        }

                        ps.setString(3, title);
                        ps.setString(4, message);
                        ps.setString(5, type);
                        ps.executeUpdate();
                    }
                });

                tx.commit();
            } catch (Exception e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    public List<Map<String, Object>> findByUserId(Integer userId) {
        List<Map<String, Object>> result = new ArrayList<>();

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                String sql = "SELECT notification_id, user_id, booking_id, " +
                    "title, message, notification_type, is_read, created_at " +
                    "FROM notifications WHERE user_id = ? " +
                    "ORDER BY created_at DESC, notification_id DESC";

                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, userId);

                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("notificationId", rs.getInt("notification_id"));

                            int bookingId = rs.getInt("booking_id");
                            row.put("bookingId",
                                rs.wasNull() ? null : bookingId);

                            row.put("title", rs.getString("title"));
                            row.put("message", rs.getString("message"));
                            row.put("type", rs.getString("notification_type"));
                            row.put("read", rs.getBoolean("is_read"));

                            java.sql.Timestamp timestamp = rs.getTimestamp("created_at");
                            row.put("createdAt",
                                timestamp == null ? null : timestamp.toLocalDateTime().toString());

                            result.add(row);
                        }
                    }
                }
            });
        }

        return result;
    }

    public int countUnread(Integer userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.doReturningWork(connection -> {
                String sql = "SELECT COUNT(*) FROM notifications " +
                    "WHERE user_id = ? AND is_read = FALSE";

                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, userId);

                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? rs.getInt(1) : 0;
                    }
                }
            });
        }
    }

    public boolean markRead(Integer notificationId, Integer userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();

            try {
                int updated = session.doReturningWork(connection -> {
                    String sql = "UPDATE notifications SET is_read = TRUE " +
                        "WHERE notification_id = ? AND user_id = ?";

                    try (PreparedStatement ps = connection.prepareStatement(sql)) {
                        ps.setInt(1, notificationId);
                        ps.setInt(2, userId);
                        return ps.executeUpdate();
                    }
                });

                tx.commit();
                return updated > 0;
            } catch (Exception e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    public int markAllRead(Integer userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();

            try {
                int updated = session.doReturningWork(connection -> {
                    String sql = "UPDATE notifications SET is_read = TRUE " +
                        "WHERE user_id = ? AND is_read = FALSE";

                    try (PreparedStatement ps = connection.prepareStatement(sql)) {
                        ps.setInt(1, userId);
                        return ps.executeUpdate();
                    }
                });

                tx.commit();
                return updated;
            } catch (Exception e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }
}