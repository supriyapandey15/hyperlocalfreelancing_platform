
package com.skillsphere.controller;

import com.skillsphere.util.HibernateUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.hibernate.Session;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@WebServlet("/admin-applications")
public class AdminApplicationsServlet extends HttpServlet {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession adminSession = request.getSession(false);

        if (adminSession == null
                || adminSession.getAttribute("adminId") == null
                || !"ADMIN".equals(adminSession.getAttribute("adminRole"))) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    "{\"error\":\"Admin login required\"}");
            return;
        }

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            List<Object[]> rows = session.createNativeQuery(
                "SELECT ja.application_id, j.title, u.full_name, " +
                "ja.applied_at, ja.status " +
                "FROM job_applications ja " +
                "LEFT JOIN jobs j ON ja.job_id = j.job_id " +
                "LEFT JOIN users u ON ja.freelancer_id = u.user_id " +
                "ORDER BY ja.application_id DESC",
                Object[].class
            ).getResultList();

            StringBuilder json = new StringBuilder("[");
            boolean first = true;

            for (Object[] row : rows) {
                if (!first) {
                    json.append(",");
                }
                first = false;

                json.append("{")
                    .append("\"id\":").append(number(row[0])).append(",")
                    .append("\"jobTitle\":").append(jsonString(row[1])).append(",")
                    .append("\"freelancer\":").append(jsonString(row[2])).append(",")
                    .append("\"appliedAt\":").append(jsonString(formatDate(row[3]))).append(",")
                    .append("\"status\":").append(jsonString(row[4]))
                    .append("}");
            }

            json.append("]");
            response.getWriter().write(json.toString());

        } catch (Exception e) {
            getServletContext().log(
                    "Unable to load admin applications", e);

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            response.getWriter().write(
                    "{\"error\":\"Unable to load applications. Check database column names.\"}");
        }
    }

    private String number(Object value) {
        if (value == null) return "null";

        try {
            return String.valueOf(Long.parseLong(value.toString()));
        } catch (NumberFormatException e) {
            return "null";
        }
    }

    private String jsonString(Object value) {
        if (value == null) return "null";

        String text = String.valueOf(value);

        return "\"" + text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t") + "\"";
    }

    private String formatDate(Object value) {
        if (value == null) return "";

        if (value instanceof Timestamp) {
            return ((Timestamp) value)
                    .toLocalDateTime().format(FORMATTER);
        }

        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(FORMATTER);
        }

        return String.valueOf(value);
    }
}
