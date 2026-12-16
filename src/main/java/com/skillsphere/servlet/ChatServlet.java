
package com.skillsphere.servlet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.io.IOException;
import java.sql.*;
import java.util.*;

@WebServlet("/api/chat/*")
public class ChatServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final ObjectMapper mapper = new ObjectMapper();

    private Integer currentUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object value = session.getAttribute("userId");

        if (value instanceof Number) {
            return ((Number) value).intValue();
        }

        if (value != null) {
            try {
                return Integer.valueOf(value.toString());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        return null;
    }

    private String currentRole(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return "";
        }

        Object role = session.getAttribute("userRole");
        return role == null ? "" : role.toString().toUpperCase();
    }

    private void sendJson(
            HttpServletResponse response,
            int status,
            Object data) throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        mapper.writeValue(response.getWriter(), data);
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("error", message);
        return result;
    }

    private Integer positiveInt(String value) {
        try {
            int number = Integer.parseInt(value);
            return number > 0 ? number : null;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isParticipant(
            Connection connection,
            int conversationId,
            int userId) throws SQLException {

        String sql =
            "SELECT 1 FROM chat_conversations " +
            "WHERE conversation_id = ? " +
            "AND (customer_id = ? OR freelancer_id = ?)";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean isFreelancer(
            Connection connection,
            int freelancerId) throws SQLException {

        String sql =
            "SELECT 1 FROM users " +
            "WHERE user_id = ? AND UPPER(role) = 'FREELANCER'";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, freelancerId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        Integer userId = currentUserId(request);

        if (userId == null) {
            sendJson(response, 401, error("Please log in first."));
            return;
        }

        String path = request.getPathInfo();

        if (path == null || path.equals("/") ||
                path.equals("/conversations")) {
            getConversations(userId, response);
            return;
        }

        if (path.equals("/messages")) {
            Integer conversationId =
                positiveInt(request.getParameter("conversationId"));

            if (conversationId == null) {
                sendJson(response, 400,
                    error("A valid conversationId is required."));
                return;
            }

            getMessages(userId, conversationId, response);
            return;
        }

        sendJson(response, 404, error("Unknown chat endpoint."));
    }

    private void getConversations(
            int userId,
            HttpServletResponse response) throws IOException {

        List<Map<String, Object>> conversations = new ArrayList<>();

        String sql =
            "SELECT c.conversation_id, c.customer_id, c.freelancer_id, " +
            "c.created_at, c.updated_at, " +
            "CASE WHEN c.customer_id = ? THEN f.full_name " +
            "ELSE cu.full_name END AS other_user_name, " +
            "CASE WHEN c.customer_id = ? THEN c.freelancer_id " +
            "ELSE c.customer_id END AS other_user_id, " +
            "(SELECT m.message_text FROM chat_messages m " +
            "WHERE m.conversation_id = c.conversation_id " +
            "ORDER BY m.message_id DESC LIMIT 1) AS last_message, " +
            "(SELECT m.created_at FROM chat_messages m " +
            "WHERE m.conversation_id = c.conversation_id " +
            "ORDER BY m.message_id DESC LIMIT 1) AS last_message_at, " +
            "(SELECT COUNT(*) FROM chat_messages m " +
            "WHERE m.conversation_id = c.conversation_id " +
            "AND m.sender_id <> ? AND m.is_read = FALSE) AS unread_count " +
            "FROM chat_conversations c " +
            "JOIN users cu ON cu.user_id = c.customer_id " +
            "JOIN users f ON f.user_id = c.freelancer_id " +
            "WHERE c.customer_id = ? OR c.freelancer_id = ? " +
            "ORDER BY c.updated_at DESC";

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, userId);
                    ps.setInt(2, userId);
                    ps.setInt(3, userId);
                    ps.setInt(4, userId);
                    ps.setInt(5, userId);

                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("conversationId",
                                rs.getInt("conversation_id"));
                            row.put("customerId",
                                rs.getInt("customer_id"));
                            row.put("freelancerId",
                                rs.getInt("freelancer_id"));
                            row.put("otherUserId",
                                rs.getInt("other_user_id"));
                            row.put("otherUserName",
                                rs.getString("other_user_name"));
                            row.put("lastMessage",
                                rs.getString("last_message"));
                            row.put("lastMessageAt",
                                rs.getTimestamp("last_message_at"));
                            row.put("unreadCount",
                                rs.getInt("unread_count"));
                            row.put("updatedAt",
                                rs.getTimestamp("updated_at"));

                            conversations.add(row);
                        }
                    }
                }
            });

            sendJson(response, 200, conversations);

        } catch (Exception e) {
            log("Unable to load chat conversations", e);
            sendJson(response, 500, error("Unable to load conversations."));
        }
    }

    private void getMessages(
            int userId,
            int conversationId,
            HttpServletResponse response) throws IOException {

        List<Map<String, Object>> messages = new ArrayList<>();

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            session.doWork(connection -> {
                if (!isParticipant(connection, conversationId, userId)) {
                    throw new SecurityException("NOT_A_PARTICIPANT");
                }

                String sql =
                    "SELECT m.message_id, m.conversation_id, m.sender_id, " +
                    "u.full_name AS sender_name, m.message_text, " +
                    "m.is_read, m.created_at " +
                    "FROM chat_messages m " +
                    "JOIN users u ON u.user_id = m.sender_id " +
                    "WHERE m.conversation_id = ? " +
                    "ORDER BY m.message_id ASC";

                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, conversationId);

                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("messageId", rs.getLong("message_id"));
                            row.put("conversationId",
                                rs.getInt("conversation_id"));
                            row.put("senderId", rs.getInt("sender_id"));
                            row.put("senderName", rs.getString("sender_name"));
                            row.put("message", rs.getString("message_text"));
                            row.put("isRead", rs.getBoolean("is_read"));
                            row.put("createdAt", rs.getTimestamp("created_at"));
                            messages.add(row);
                        }
                    }
                }

                // Mark messages from the other participant as read.
                try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE chat_messages SET is_read = TRUE " +
                    "WHERE conversation_id = ? AND sender_id <> ?")) {
                    ps.setInt(1, conversationId);
                    ps.setInt(2, userId);
                    ps.executeUpdate();
                }
            });

            sendJson(response, 200, messages);

        } catch (SecurityException e) {
            sendJson(response, 403,
                error("You cannot access this conversation."));
        } catch (Exception e) {
            log("Unable to load chat messages", e);
            sendJson(response, 500, error("Unable to load messages."));
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        Integer userId = currentUserId(request);

        if (userId == null) {
            sendJson(response, 401, error("Please log in first."));
            return;
        }

        String path = request.getPathInfo();

        if ("/conversations".equals(path)) {
            createConversation(request, response, userId);
            return;
        }

        if ("/messages".equals(path)) {
            sendMessage(request, response, userId);
            return;
        }

        sendJson(response, 404, error("Unknown chat endpoint."));
    }

    private void createConversation(
            HttpServletRequest request,
            HttpServletResponse response,
            int userId) throws IOException {

        if (!"CUSTOMER".equals(currentRole(request))) {
            sendJson(response, 403,
                error("Only customers can start a conversation."));
            return;
        }

        JsonNode body = mapper.readTree(request.getInputStream());
        Integer freelancerId = body.hasNonNull("freelancerId")
            ? positiveInt(body.get("freelancerId").asText())
            : null;

        if (freelancerId == null || freelancerId == userId) {
            sendJson(response, 400, error("Valid freelancerId is required."));
            return;
        }

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();

            try {
                final int customerId = userId;
                final int targetFreelancerId = freelancerId;
                final int[] conversationId = new int[1];

                session.doWork(connection -> {
                    if (!isFreelancer(connection, targetFreelancerId)) {
                        throw new IllegalArgumentException("INVALID_FREELANCER");
                    }

                    String insert =
                        "INSERT INTO chat_conversations " +
                        "(customer_id, freelancer_id) VALUES (?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "conversation_id = LAST_INSERT_ID(conversation_id)";

                    try (PreparedStatement ps = connection.prepareStatement(
                            insert, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, customerId);
                        ps.setInt(2, targetFreelancerId);
                        ps.executeUpdate();

                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) {
                                conversationId[0] = keys.getInt(1);
                            }
                        }
                    }

                    if (conversationId[0] == 0) {
                        try (PreparedStatement ps = connection.prepareStatement(
                            "SELECT conversation_id FROM chat_conversations " +
                            "WHERE customer_id = ? AND freelancer_id = ?")) {
                            ps.setInt(1, customerId);
                            ps.setInt(2, targetFreelancerId);

                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next()) {
                                    conversationId[0] = rs.getInt(1);
                                }
                            }
                        }
                    }
                });

                tx.commit();

                sendJson(response, 200, Collections.singletonMap(
                    "conversationId", conversationId[0]));

            } catch (IllegalArgumentException e) {
                if (tx.isActive()) tx.rollback();
                sendJson(response, 400, error("Freelancer account not found."));
            } catch (Exception e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }

        } catch (Exception e) {
            log("Unable to create conversation", e);
            if (!response.isCommitted()) {
                sendJson(response, 500, error("Unable to start conversation."));
            }
        }
    }

    private void sendMessage(
            HttpServletRequest request,
            HttpServletResponse response,
            int userId) throws IOException {

        JsonNode body = mapper.readTree(request.getInputStream());

        Integer conversationId = body.hasNonNull("conversationId")
            ? positiveInt(body.get("conversationId").asText())
            : null;

        String message = body.hasNonNull("message")
            ? body.get("message").asText().trim()
            : "";

        if (conversationId == null || message.isEmpty() || message.length() > 4000) {
            sendJson(response, 400, error(
                "Provide a conversationId and a message of 1–4000 characters."));
            return;
        }

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();

            try {
                final long[] messageId = new long[1];
                final int chatId = conversationId;
                final String messageText = message;

                session.doWork(connection -> {
                    if (!isParticipant(connection, chatId, userId)) {
                        throw new SecurityException("NOT_A_PARTICIPANT");
                    }

                    String sql =
                        "INSERT INTO chat_messages " +
                        "(conversation_id, sender_id, message_text) " +
                        "VALUES (?, ?, ?)";

                    try (PreparedStatement ps = connection.prepareStatement(
                            sql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, chatId);
                        ps.setInt(2, userId);
                        ps.setString(3, messageText);
                        ps.executeUpdate();

                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) {
                                messageId[0] = keys.getLong(1);
                            }
                        }
                    }

                    try (PreparedStatement ps = connection.prepareStatement(
                        "UPDATE chat_conversations SET updated_at = CURRENT_TIMESTAMP " +
                        "WHERE conversation_id = ?")) {
                        ps.setInt(1, chatId);
                        ps.executeUpdate();
                    }
                });

                tx.commit();

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("messageId", messageId[0]);
                result.put("conversationId", conversationId);
                result.put("senderId", userId);
                result.put("message", messageText);
                result.put("success", true);

                sendJson(response, 201, result);

            } catch (SecurityException e) {
                if (tx.isActive()) tx.rollback();
                sendJson(response, 403,
                    error("You cannot send messages to this conversation."));
            } catch (Exception e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }

        } catch (Exception e) {
            log("Unable to send chat message", e);
            if (!response.isCommitted()) {
                sendJson(response, 500, error("Unable to send message."));
            }
        }
    }
}
