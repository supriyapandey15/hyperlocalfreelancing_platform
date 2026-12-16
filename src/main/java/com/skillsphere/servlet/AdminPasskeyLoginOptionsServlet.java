
package com.skillsphere.servlet;

import com.skillsphere.util.WebAuthnConfig;
import com.yubico.webauthn.AssertionRequest;
import com.yubico.webauthn.StartAssertionOptions;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/admin-passkey-login-options")
public class AdminPasskeyLoginOptionsServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        HttpSession session = request.getSession(false);

        if (session == null
                || session.getAttribute("pendingAdminId") == null
                || session.getAttribute("pendingAdminUsername") == null
                || Boolean.TRUE.equals(
                    session.getAttribute("adminAuthenticationComplete"))) {

            response.sendError(
                HttpServletResponse.SC_UNAUTHORIZED,
                "Please verify your admin password first."
            );
            return;
        }

        try {
            String username = session
                    .getAttribute("pendingAdminUsername")
                    .toString();

            AssertionRequest assertionRequest =
                    WebAuthnConfig.getRelyingParty().startAssertion(
                        StartAssertionOptions.builder()
                            .username(username)
                            .build()
                    );

            // Save the request so it can be verified in the next step.
            session.setAttribute(
                "pendingAdminAssertionRequest",
                assertionRequest
            );

            response.getWriter().write(
                assertionRequest.toCredentialsGetJson()
            );

        } catch (Exception e) {
            getServletContext().log(
                "Unable to create admin passkey challenge.", e
            );

            response.sendError(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "Unable to start passkey authentication."
            );
        }
    }
}
