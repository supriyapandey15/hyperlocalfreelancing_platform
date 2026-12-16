
package com.skillsphere.servlet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import com.skillsphere.dao.PasswordResetDAO;
import com.skillsphere.dao.UserDAO;
import com.skillsphere.model.PasswordResetToken;
import com.skillsphere.model.User;
import com.skillsphere.service.EmailService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/forgot-password")
public class ForgotPasswordServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final UserDAO userDAO = new UserDAO();
    private final PasswordResetDAO resetDAO = new PasswordResetDAO();
    private final EmailService emailService = new EmailService();

    private final SecureRandom random = new SecureRandom();

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        response.setContentType("text/plain;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");

        String email = request.getParameter("email");

        if (email == null || email.isBlank() || email.length() > 254) {
            response.setStatus(400);
            response.getWriter().write("INVALID_EMAIL");
            return;
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        try {
            User user = userDAO.findByEmail(email);

            // Same response for unknown and known addresses.
            if (user != null) {
                byte[] bytes = new byte[32];
                random.nextBytes(bytes);

                String rawToken = Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(bytes);

                String tokenHash = sha256(rawToken);

                resetDAO.invalidateUnusedTokens(user.getUserId());

                PasswordResetToken token = new PasswordResetToken();
                token.setUserId(user.getUserId());
                token.setTokenHash(tokenHash);
                token.setExpiresAt(LocalDateTime.now().plusMinutes(15));
                token.setUsed(false);

                resetDAO.save(token);

                String baseUrl = System.getenv("SKILLSPHERE_BASE_URL");

                if (baseUrl == null || baseUrl.isBlank()) {
                    throw new IllegalStateException(
                            "SKILLSPHERE_BASE_URL is not configured.");
                }

                baseUrl = baseUrl.replaceAll("/+$", "");

                String resetLink = baseUrl
                        + "/reset-password.html?token="
                        + java.net.URLEncoder.encode(
                                rawToken, StandardCharsets.UTF_8);

                try {
                    emailService.sendPasswordResetEmail(email, resetLink);
                } catch (Exception mailError) {
                    // Invalidate the token if the email could not be sent.
                    resetDAO.invalidateUnusedTokens(user.getUserId());
                    throw mailError;
                }
            }

            response.setStatus(200);
            response.getWriter().write(
                    "If an account matches that email, "
                    + "a password reset link will be sent.");

        } catch (Exception e) {
            getServletContext().log(
                    "Password recovery request failed.", e);

            response.setStatus(500);
            response.getWriter().write("REQUEST_FAILED");
        }
    }

    private String sha256(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));

        return HexFormat.of().formatHex(digest);
    }
}
