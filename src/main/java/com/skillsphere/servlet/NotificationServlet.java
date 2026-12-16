package com.skillsphere.servlet;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsphere.dao.NotificationDAO;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/api/notifications/*")
public class NotificationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final NotificationDAO dao = new NotificationDAO();
    private final ObjectMapper mapper = new ObjectMapper();

    private Integer getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object id = session.getAttribute("userId");

        try {
            return id == null ? null : Integer.valueOf(id.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void sendJson(HttpServletResponse response, int status,
                          Object data) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getWriter(), data);
    }

    private Integer parseId(String text) {
        try {
            return Integer.valueOf(text);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        Integer userId = getUserId(request);

        if (userId == null) {
            sendJson(response, 401, Map.of("message", "Please log in first."));
            return;
        }

        String path = request.getPathInfo();

        try {
            if (path == null || "/".equals(path)) {
                sendJson(response, 200, dao.findByUserId(userId));
                return;
            }

            if ("/unread-count".equals(path)) {
                sendJson(response, 200,
                    Map.of("unreadCount", dao.countUnread(userId)));
                return;
            }

            sendJson(response, 404, Map.of("message", "Endpoint not found."));

        } catch (Exception e) {
            getServletContext().log("Unable to load notifications", e);
            sendJson(response, 500,
                Map.of("message", "Unable to load notifications."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response) throws IOException {

        Integer userId = getUserId(request);

        if (userId == null) {
            sendJson(response, 401, Map.of("message", "Please log in first."));
            return;
        }

        String path = request.getPathInfo();

        try {
            if ("/read-all".equals(path)) {
                int updated = dao.markAllRead(userId);
                sendJson(response, 200,
                    Map.of("message", "Notifications marked as read.",
                           "updated", updated));
                return;
            }

            if (path != null && path.matches("/\\d+/read")) {
                String[] parts = path.split("/");
                Integer notificationId = parseId(parts[1]);

                if (notificationId == null) {
                    sendJson(response, 400,
                        Map.of("message", "Invalid notification ID."));
                    return;
                }

                boolean updated = dao.markRead(notificationId, userId);

                if (updated) {
                    sendJson(response, 200,
                        Map.of("message", "Notification marked as read."));
                } else {
                    sendJson(response, 404,
                        Map.of("message", "Notification not found."));
                }
                return;
            }

            sendJson(response, 404, Map.of("message", "Endpoint not found."));

        } catch (Exception e) {
            getServletContext().log("Unable to update notification", e);
            sendJson(response, 500,
                Map.of("message", "Unable to update notification."));
        }
    }
}