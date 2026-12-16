
package com.skillsphere.servlet;

import com.skillsphere.util.HibernateUtil;
import com.skillsphere.util.WebAuthnConfig;

import com.yubico.webauthn.AssertionRequest;
import com.yubico.webauthn.AssertionResult;
import com.yubico.webauthn.FinishAssertionOptions;

import com.yubico.webauthn.data.AuthenticatorAssertionResponse;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.ClientAssertionExtensionOutputs;
import com.yubico.webauthn.data.PublicKeyCredential;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Optional;

@WebServlet("/admin-passkey-login-verify")
public class AdminPasskeyLoginVerifyServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private void sendJson(
            HttpServletResponse response,
            int status,
            String json) throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(json);
    }

    private String readRequestBody(
            HttpServletRequest request) throws IOException {

        StringBuilder body = new StringBuilder();

        try (BufferedReader reader = request.getReader()) {
            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        return body.toString();
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        // 1. Check the existing admin login session.
        HttpSession session = request.getSession(false);

        if (session == null
                || session.getAttribute("pendingAdminId") == null
                || session.getAttribute("pendingAdminUsername") == null
                || !(session.getAttribute(
                        "pendingAdminAssertionRequest")
                        instanceof AssertionRequest)
                || Boolean.TRUE.equals(
                        session.getAttribute(
                                "adminAuthenticationComplete"))) {

            sendJson(
                response,
                HttpServletResponse.SC_UNAUTHORIZED,
                "{\"success\":false,\"message\":\"Your admin login session has expired. Please sign in with your admin password again.\"}"
            );
            return;
        }

        // 2. Read the pending login information.
        final int adminId;
        final String username;
        final String adminName;
        final AssertionRequest assertionRequest;

        try {
            adminId = ((Number) session.getAttribute(
                    "pendingAdminId")).intValue();

            username = session.getAttribute(
                    "pendingAdminUsername").toString();

            Object nameAttribute =
                    session.getAttribute("pendingAdminName");

            adminName = nameAttribute == null
                    ? username
                    : nameAttribute.toString();

            assertionRequest = (AssertionRequest)
                    session.getAttribute(
                            "pendingAdminAssertionRequest");

        } catch (Exception e) {
            sendJson(
                response,
                HttpServletResponse.SC_UNAUTHORIZED,
                "{\"success\":false,\"message\":\"The pending admin login information is invalid. Please sign in again.\"}"
            );
            return;
        }

        // 3. Read and parse the browser's WebAuthn assertion.
        final PublicKeyCredential<
                AuthenticatorAssertionResponse,
                ClientAssertionExtensionOutputs> credential;

        try {
            String body = readRequestBody(request);

            if (body == null || body.trim().isEmpty()) {
                sendJson(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "{\"success\":false,\"message\":\"The passkey assertion is empty.\"}"
                );
                return;
            }

            credential =
                    PublicKeyCredential.parseAssertionResponseJson(
                            body);

        } catch (Exception e) {
            getServletContext().log(
                    "Invalid admin passkey assertion request.", e);

            sendJson(
                response,
                HttpServletResponse.SC_BAD_REQUEST,
                "{\"success\":false,\"message\":\"The passkey response is invalid. Please try again.\"}"
            );
            return;
        }

        // 4. Verify the challenge, credential, origin, RP ID
        //    and assertion signature using the configured RelyingParty.
        final AssertionResult result;

        try {
            result = WebAuthnConfig.getRelyingParty()
                    .finishAssertion(
                        FinishAssertionOptions.builder()
                            .request(assertionRequest)
                            .response(credential)
                            .build()
                    );

        } catch (Exception e) {
            getServletContext().log(
                    "WebAuthn assertion verification failed.", e);

            sendJson(
                response,
                HttpServletResponse.SC_UNAUTHORIZED,
                "{\"success\":false,\"message\":\"Passkey verification failed. Please sign in again.\"}"
            );
            return;
        }

        // 5. Require successful verification and the expected admin.
        Optional<String> verifiedUsername = Optional.of(result.getUsername());

        if (!result.isSuccess()
                || !result.isUserVerified()
                || !verifiedUsername.isPresent()
                || !username.equalsIgnoreCase(
                        verifiedUsername.get())) {

            sendJson(
                response,
                HttpServletResponse.SC_UNAUTHORIZED,
                "{\"success\":false,\"message\":\"Passkey verification failed. The credential or admin identity could not be verified.\"}"
            );
            return;
        }

        // 6. Update the stored signature counter for this admin.
        ByteArray verifiedCredentialId =
                result.getCredential().getCredentialId();

        String credentialIdBase64Url =
                verifiedCredentialId.getBase64Url();

        try (Session dbSession =
                    HibernateUtil.getSessionFactory().openSession()) {

            Transaction transaction = null;

            try {
                transaction = dbSession.beginTransaction();

                int updated = dbSession.createNativeMutationQuery(
                    "UPDATE admin_passkey_credentials " +
                    "SET signature_counter = :counter " +
                    "WHERE admin_id = :adminId " +
                    "AND credential_id = :credentialId"
                )
                .setParameter(
                    "counter", result.getSignatureCount())
                .setParameter("adminId", adminId)
                .setParameter(
                    "credentialId", credentialIdBase64Url)
                .executeUpdate();

                if (updated != 1) {
                    transaction.rollback();
                    transaction = null;

                    sendJson(
                        response,
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "{\"success\":false,\"message\":\"The verified passkey was not found for this admin account.\"}"
                    );
                    return;
                }

                transaction.commit();
                transaction = null;

            } catch (Exception e) {
                if (transaction != null
                        && transaction.isActive()) {
                    transaction.rollback();
                }

                throw e;
            }
        } catch (Exception e) {
            getServletContext().log(
                    "Could not update the admin passkey counter.", e);

            sendJson(
                response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "{\"success\":false,\"message\":\"Unable to complete admin authentication. Please try again.\"}"
            );
            return;
        }

        // 7. Rotate the session ID after successful authentication.
        try {
            request.changeSessionId();

            session.setAttribute("adminId", adminId);
            session.setAttribute("adminRole", "ADMIN");
            session.setAttribute("adminName", adminName);
            session.setAttribute(
                    "adminAuthenticationComplete", Boolean.TRUE);

            session.removeAttribute(
                    "pendingAdminAssertionRequest");
            session.removeAttribute("pendingAdminId");
            session.removeAttribute("pendingAdminUsername");
            session.removeAttribute("pendingAdminName");
            session.removeAttribute("pendingAdminEmail");

            session.setMaxInactiveInterval(30 * 60);

            // Update this path if your dashboard has a different filename.
            sendJson(
                response,
                HttpServletResponse.SC_OK,
                "{\"success\":true,\"redirect\":\"admin-dashboard.html\"}"
            );

        } catch (Exception e) {
            getServletContext().log(
                    "Could not establish the authenticated admin session.",
                    e);

            sendJson(
                response,
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                "{\"success\":false,\"message\":\"Unable to establish the admin session. Please sign in again.\"}"
            );
        }
    }
}
