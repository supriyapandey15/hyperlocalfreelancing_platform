
package com.skillsphere.servlet;

import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.hibernate.Session;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@WebServlet("/admin-passkey-setup-authorize")
public class AdminPasskeySetupAuthorizeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private void noCache(HttpServletResponse response) {
        response.setHeader("Cache-Control",
                "no-store, no-cache, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("X-Content-Type-Options", "nosniff");
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        noCache(response);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        // Require the preceding administrator password check.
        if (session == null
                || session.getAttribute("pendingAdminId") == null
                || session.getAttribute("pendingAdminUsername") == null
                || Boolean.TRUE.equals(
                    session.getAttribute("adminAuthenticationComplete"))) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                    "{\"error\":\"ADMIN_PASSWORD_STEP_REQUIRED\"}");
            return;
        }

        String configuredSecret = System.getenv(
                "SKILLSPHERE_ADMIN_PASSKEY_SETUP_SECRET");

        String suppliedSecret = request.getParameter("setupSecret");

        if (configuredSecret == null
                || configuredSecret.isEmpty()
                || suppliedSecret == null
                || suppliedSecret.isEmpty()) {

            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "{\"error\":\"SETUP_AUTHORIZATION_FAILED\"}");
            return;
        }

        boolean secretMatches = MessageDigest.isEqual(
                configuredSecret.getBytes(StandardCharsets.UTF_8),
                suppliedSecret.getBytes(StandardCharsets.UTF_8));

        if (!secretMatches) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "{\"error\":\"SETUP_AUTHORIZATION_FAILED\"}");
            return;
        }

        try (Session db = HibernateUtil.getSessionFactory().openSession()) {

            Object result = db.createNativeQuery(
                    "SELECT s.consumed_at, " +
                    "(SELECT COUNT(*) FROM admin_passkey_credentials) " +
                    "FROM admin_passkey_setup_state s WHERE s.id = 1")
                    .uniqueResult();

            if (!(result instanceof Object[])) {
                response.setStatus(
                        HttpServletResponse.SC_CONFLICT);
                response.getWriter().write(
                        "{\"error\":\"SETUP_STATE_UNAVAILABLE\"}");
                return;
            }

            Object[] state = (Object[]) result;

            boolean alreadyConsumed = state[0] != null;
            long credentialCount =
                    ((Number) state[1]).longValue();

            if (alreadyConsumed || credentialCount > 0) {
                response.setStatus(
                        HttpServletResponse.SC_CONFLICT);
                response.getWriter().write(
                        "{\"error\":\"ENROLLMENT_NOT_AVAILABLE\"}");
                return;
            }

            // Short-lived authorization for this session only.
            session.setAttribute(
                    "adminPasskeyEnrollmentAuthorized",
                    Boolean.TRUE);

            session.setMaxInactiveInterval(300);

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(
                    "{\"authorized\":true," +
                    "\"message\":\"SETUP_AUTHORIZED\"}");

        } catch (Exception e) {
            getServletContext().log(
                    "Admin passkey setup authorization failed.", e);

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                    "{\"error\":\"SETUP_AUTHORIZATION_ERROR\"}");
        }
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        noCache(response);
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }
}
