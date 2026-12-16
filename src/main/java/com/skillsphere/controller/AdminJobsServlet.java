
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

@WebServlet("/admin-jobs")
public class AdminJobsServlet extends HttpServlet {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession httpSession = request.getSession(false);

        if (httpSession == null
                || httpSession.getAttribute("adminId") == null
                || !"ADMIN".equals(httpSession.getAttribute("adminRole"))) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    "{\"error\":\"Admin login required\"}");
            return;
        }

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            List<Object[]> jobs = session.createNativeQuery(
                    "SELECT * FROM jobs ORDER BY 1 DESC",
                    Object[].class
            ).getResultList();

            StringBuilder json = new StringBuilder("[");
            boolean first = true;

            for (Object[] job : jobs) {
                if (!first) {
                    json.append(",");
                }
                first = false;

                json.append("{")
                    .append("\"id\":").append(number(job[0])).append(",")
                    .append("\"title\":").append(jsonString(value(job, 1))).append(",")
                    .append("\"description\":").append(jsonString(value(job, 2))).append(",")
                    .append("\"status\":").append(jsonString(value(job, job.length - 1))).append(",")
                    .append("\"createdAt\":").append(jsonString(findDate(job)))
                    .append("}");
            }

            json.append("]");
            response.getWriter().write(json.toString());

        } catch (Exception e) {
            getServletContext().log("Unable to load admin jobs", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"error\":\"Unable to load jobs. Check server logs and table columns.\"}");
        }
    }

    private String value(Object[] row, int index) {
        if (index < 0 || index >= row.length || row[index] == null) {
            return "";
        }
        return String.valueOf(row[index]);
    }

    private String findDate(Object[] row) {
        for (Object item : row) {
            if (item instanceof Timestamp) {
                return ((Timestamp) item).toLocalDateTime().format(FORMATTER);
            }
            if (item instanceof java.sql.Date) {
                return ((java.sql.Date) item).toLocalDate().toString();
            }
            if (item instanceof LocalDateTime) {
                return ((LocalDateTime) item).format(FORMATTER);
            }
        }
        return "";
    }

    private String number(Object value) {
        if (value == null) return "null";
        try {
            return String.valueOf(Long.parseLong(value.toString()));
        } catch (NumberFormatException e) {
            return "null";
        }
    }

    private String jsonString(String value) {
        if (value == null) return "null";

        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t") + "\"";
    }
}
