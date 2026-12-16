
package com.skillsphere.controller;

import java.io.IOException;

import org.hibernate.Session;
import org.hibernate.SessionFactory;

import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/admin-stats")
public class AdminStatsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader(
            "Cache-Control",
            "no-store, no-cache, must-revalidate"
        );
        response.setHeader("Pragma", "no-cache");
        response.setHeader("X-Content-Type-Options", "nosniff");

        // Require completed admin authentication, including passkey.
        HttpSession httpSession = request.getSession(false);

        boolean authenticated =
                httpSession != null
                && httpSession.getAttribute("adminId") != null
                && "ADMIN".equals(
                    httpSession.getAttribute("adminRole")
                )
                && Boolean.TRUE.equals(
                    httpSession.getAttribute(
                        "adminAuthenticationComplete"
                    )
                );

        if (!authenticated) {
            response.setStatus(
                HttpServletResponse.SC_UNAUTHORIZED
            );
            response.getWriter().write(
                "{\"error\":\"Administrator authentication required.\"}"
            );
            return;
        }

        try {
            SessionFactory factory =
                    HibernateUtil.getSessionFactory();

            long totalUsers;
            long totalJobs;
            long totalApplications;

            try (Session session = factory.openSession()) {

                totalUsers = ((Number) session
                    .createNativeQuery(
                        "SELECT COUNT(*) FROM users",
                        Long.class
                    )
                    .getSingleResult()).longValue();

                totalJobs = ((Number) session
                    .createNativeQuery(
                        "SELECT COUNT(*) FROM jobs",
                        Long.class
                    )
                    .getSingleResult()).longValue();

                totalApplications = ((Number) session
                    .createNativeQuery(
                        "SELECT COUNT(*) FROM job_applications",
                        Long.class
                    )
                    .getSingleResult()).longValue();
            }

            String json = "{"
                    + "\"users\":" + totalUsers + ","
                    + "\"jobs\":" + totalJobs + ","
                    + "\"applications\":" + totalApplications
                    + "}";

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(json);

        } catch (Exception e) {
            getServletContext().log(
                "Unable to load SkillSphere admin statistics.",
                e
            );

            if (!response.isCommitted()) {
                response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR
                );
                response.getWriter().write(
                    "{\"error\":\"Unable to load dashboard statistics.\"}"
                );
            }
        }
    }
}
