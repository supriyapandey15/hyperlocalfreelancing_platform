package com.skillsphere.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/profile")
public class ProfileServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private Integer getLoggedInUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object value = session.getAttribute("userId");

        if (value instanceof Number) {
            return ((Number) value).intValue();
        }

        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        return null;
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Integer userId = getLoggedInUserId(request);

        if (userId == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                "{\"error\":\"Please log in first.\"}"
            );
            return;
        }

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            Object[] user = (Object[]) session.createNativeQuery(
                "SELECT full_name, email, phone, city " +
                "FROM users WHERE user_id = :id",
                Object[].class
            )
            .setParameter("id", userId)
            .uniqueResult();

            if (user == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write(
                    "{\"error\":\"User profile not found.\"}"
                );
                return;
            }

            String json = "{"
                + "\"fullName\":\"" + escape(user[0]) + "\","
                + "\"email\":\"" + escape(user[1]) + "\","
                + "\"phone\":\"" + escape(user[2]) + "\","
                + "\"city\":\"" + escape(user[3]) + "\""
                + "}";

            response.getWriter().write(json);

        } catch (Exception e) {
            getServletContext().log("Profile loading failed", e);

            response.setStatus(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );
            response.getWriter().write(
                "{\"error\":\"Unable to load profile.\"}"
            );
        }
    }

    @Override
    protected void doPut(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Integer userId = getLoggedInUserId(request);

        if (userId == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                "{\"error\":\"Please log in first.\"}"
            );
            return;
        }

        StringBuilder body = new StringBuilder();

        try (BufferedReader reader = request.getReader()) {
            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        String fullName = getJsonString(body.toString(), "fullName");
        String phone = getJsonString(body.toString(), "phone");
        String city = getJsonString(body.toString(), "city");

        if (fullName == null || fullName.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                "{\"error\":\"Full name is required.\"}"
            );
            return;
        }

        if (fullName.length() > 100
                || (phone != null && phone.length() > 20)
                || (city != null && city.length() > 100)) {

            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                "{\"error\":\"One or more fields exceed the allowed length.\"}"
            );
            return;
        }

        Transaction transaction = null;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            transaction = session.beginTransaction();

            int updated = session.createNativeMutationQuery(
                "UPDATE users SET full_name = :name, " +
                "phone = :phone, city = :city " +
                "WHERE user_id = :id"
            )
            .setParameter("name", fullName.trim())
            .setParameter("phone", emptyToNull(phone))
            .setParameter("city", emptyToNull(city))
            .setParameter("id", userId)
            .executeUpdate();

            if (updated == 0) {
                transaction.rollback();

                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write(
                    "{\"error\":\"User profile not found.\"}"
                );
                return;
            }

            transaction.commit();

            response.getWriter().write(
                "{\"message\":\"Profile updated successfully.\"}"
            );

        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }

            getServletContext().log("Profile update failed", e);

            response.setStatus(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );
            response.getWriter().write(
                "{\"error\":\"Unable to update profile.\"}"
            );
        }
    }

    private String emptyToNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private String getJsonString(String json, String key) {
        Pattern pattern = Pattern.compile(
            "\"" + Pattern.quote(key) +
            "\"\\s*:\\s*(null|\"(?:\\\\.|[^\"\\\\])*\")"
        );

        Matcher matcher = pattern.matcher(json);

        if (!matcher.find() || "null".equals(matcher.group(1))) {
            return null;
        }

        String value = matcher.group(1);
        value = value.substring(1, value.length() - 1);

        return value.replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n")
                    .replace("\\r", "\r")
                    .replace("\\t", "\t");
    }

    private String escape(Object value) {
        if (value == null) {
            return "";
        }

        String text = value.toString();

        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}