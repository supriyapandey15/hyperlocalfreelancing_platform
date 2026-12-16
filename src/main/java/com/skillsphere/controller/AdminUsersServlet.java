
package com.skillsphere.controller;

import java.io.IOException;
import java.util.List;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/admin-users")
public class AdminUsersServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        HttpSession adminSession = request.getSession(false);

        if (adminSession == null
                || adminSession.getAttribute("adminId") == null
                || !"ADMIN".equals(adminSession.getAttribute("adminRole"))) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED,
                    "Administrator login required.");
            return;
        }

        try {
            SessionFactory factory = HibernateUtil.getSessionFactory();

            try (Session session = factory.openSession()) {
                List<Object[]> users = session.createNativeQuery(
                    "SELECT user_id, full_name, email, phone, city, created_at "
                    + "FROM users ORDER BY user_id DESC",
                    Object[].class
                ).getResultList();

                StringBuilder json = new StringBuilder("[");
                boolean first = true;

                for (Object[] user : users) {
                    if (!first) {
                        json.append(",");
                    }
                    first = false;

                    json.append("{")
                        .append("\"id\":").append(number(user[0])).append(",")
                        .append("\"name\":").append(jsonString(user[1])).append(",")
                        .append("\"email\":").append(jsonString(user[2])).append(",")
                        .append("\"phone\":").append(jsonString(user[3])).append(",")
                        .append("\"city\":").append(jsonString(user[4])).append(",")
                        .append("\"createdAt\":").append(jsonString(user[5]))
                        .append("}");
                }

                json.append("]");
                response.getWriter().write(json.toString());
            }

        } catch (Exception e) {
            getServletContext().log("Unable to retrieve users.", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Unable to load users.");
        }
    }

    private String number(Object value) {
        if (value instanceof Number) {
            return String.valueOf(((Number) value).longValue());
        }
        return "0";
    }

    private String jsonString(Object value) {
        if (value == null) {
            return "null";
        }

        String s = value.toString();
        StringBuilder result = new StringBuilder("\"");

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);

            switch (c) {
                case '"': result.append("\\\""); break;
                case '\\': result.append("\\\\"); break;
                case '\n': result.append("\\n"); break;
                case '\r': result.append("\\r"); break;
                case '\t': result.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        result.append(String.format("\\u%04x", (int) c));
                    } else {
                        result.append(c);
                    }
            }
        }

        return result.append('"').toString();
    }
}
