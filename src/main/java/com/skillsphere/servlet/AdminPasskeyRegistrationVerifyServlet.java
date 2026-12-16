package com.skillsphere.servlet;

import com.skillsphere.util.HibernateUtil;
import com.skillsphere.util.WebAuthnConfig;
import com.yubico.webauthn.FinishRegistrationOptions;
import com.yubico.webauthn.RegistrationResult;
import com.yubico.webauthn.data.AuthenticatorAttestationResponse;
import com.yubico.webauthn.data.ClientRegistrationExtensionOutputs;
import com.yubico.webauthn.data.PublicKeyCredential;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@WebServlet("/admin-passkey-registration-verify")
public class AdminPasskeyRegistrationVerifyServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private static final int MAX_BODY_LENGTH = 16384;
	private static final String ALLOWED_ORIGIN = "http://localhost:8080";

	private void applySecurityHeaders(HttpServletResponse response) {
		response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setHeader("X-Content-Type-Options", "nosniff");
		response.setHeader("X-Frame-Options", "DENY");
		response.setHeader("Referrer-Policy", "no-referrer");
	}

	private void writeJson(HttpServletResponse response, int status, String json) throws IOException {

		response.setStatus(status);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write(json);
	}

	private boolean isAllowedOrigin(HttpServletRequest request) {
		String origin = request.getHeader("Origin");

		if (origin == null) {
			return false;
		}

		return MessageDigest.isEqual(ALLOWED_ORIGIN.getBytes(StandardCharsets.UTF_8),
				origin.getBytes(StandardCharsets.UTF_8));
	}

	private String readBody(HttpServletRequest request) throws IOException {
		StringBuilder body = new StringBuilder();

		try (BufferedReader reader = request.getReader()) {
			char[] buffer = new char[2048];
			int count;

			while ((count = reader.read(buffer)) != -1) {
				body.append(buffer, 0, count);

				if (body.length() > MAX_BODY_LENGTH) {
					throw new IOException("Request body too large");
				}
			}
		}

		return body.toString();
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		applySecurityHeaders(response);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");

		// 1. Validate the request origin.
		if (!isAllowedOrigin(request)) {
			writeJson(response, HttpServletResponse.SC_FORBIDDEN, "{\"error\":\"INVALID_ORIGIN\"}");
			return;
		}

		// 2. Require an authorized, pending admin session.
		HttpSession httpSession = request.getSession(false);

		if (httpSession == null || httpSession.getAttribute("pendingAdminId") == null
				|| !Boolean.TRUE.equals(httpSession.getAttribute("adminPasskeyEnrollmentAuthorized"))
				|| Boolean.TRUE.equals(httpSession.getAttribute("adminAuthenticationComplete"))) {

			writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, "{\"error\":\"ENROLLMENT_NOT_AUTHORIZED\"}");
			return;
		}

		// 3. Retrieve the registration challenge.
		Object optionsObject = httpSession.getAttribute("pendingPasskeyRegistrationOptions");

		if (!(optionsObject instanceof PublicKeyCredentialCreationOptions)) {

			writeJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"REGISTRATION_CHALLENGE_MISSING\"}");
			return;
		}

		/*
		 * Remove the challenge before processing the response. A failed attempt must
		 * obtain fresh registration options.
		 */
		httpSession.removeAttribute("pendingPasskeyRegistrationOptions");

		try {
			// 4. Read and validate the WebAuthn registration response.
			String body = readBody(request);

			if (body.trim().isEmpty()) {
				writeJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"EMPTY_REQUEST_BODY\"}");
				return;
			}

			PublicKeyCredential<AuthenticatorAttestationResponse, ClientRegistrationExtensionOutputs> credential = PublicKeyCredential
					.parseRegistrationResponseJson(body);

			PublicKeyCredentialCreationOptions options = (PublicKeyCredentialCreationOptions) optionsObject;

			// 5. Verify the registration response cryptographically.
			RegistrationResult result = WebAuthnConfig.getRelyingParty().finishRegistration(
					FinishRegistrationOptions.builder().request(options).response(credential).build());

			// 6. Require user verification.
			if (!result.isUserVerified()) {
				writeJson(response, HttpServletResponse.SC_FORBIDDEN, "{\"error\":\"USER_VERIFICATION_REQUIRED\"}");
				return;
			}

			int adminId;

			try {
				adminId = Integer.parseInt(httpSession.getAttribute("pendingAdminId").toString());
			} catch (NumberFormatException e) {
				writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, "{\"error\":\"INVALID_ADMIN_SESSION\"}");
				return;
			}

			/*
			 * Keep the encodings consistent with the credential repository: credential ID:
			 * Base64 URL-safe, without padding. COSE public key: standard Base64.
			 */
			String credentialId = Base64.getUrlEncoder().withoutPadding()
					.encodeToString(result.getKeyId().getId().getBytes());

			String publicKey = Base64.getEncoder().encodeToString(result.getPublicKeyCose().getBytes());

			// 7. Save the credential and consume setup state atomically.
			try (Session db = HibernateUtil.getSessionFactory().openSession()) {

				Transaction tx = db.beginTransaction();

				try {
					/*
					 * Lock the setup-state row. This serializes competing initial-enrollment
					 * requests.
					 */
					Object stateResult = db.createNativeQuery(
							"SELECT id, consumed_at " + "FROM admin_passkey_setup_state " + "WHERE id = 1 FOR UPDATE")
							.uniqueResult();

					if (stateResult == null) {
						throw new IllegalStateException("Setup state row is missing");
					}

					Object[] state = (Object[]) stateResult;

					if (state[1] != null) {
						throw new IllegalStateException("Setup state has already been consumed");
					}

					Number count = (Number) db.createNativeQuery("SELECT COUNT(*) " + "FROM admin_passkey_credentials")
							.uniqueResult();

					if (count == null || count.longValue() != 0L) {
						throw new IllegalStateException("Initial enrollment is closed");
					}

					db.createNativeQuery("INSERT INTO admin_passkey_credentials "
							+ "(admin_id, credential_id, public_key_cose, " + "signature_counter) "
							+ "VALUES (:adminId, :credentialId, " + ":publicKey, :counter)")
							.setParameter("adminId", adminId).setParameter("credentialId", credentialId)
							.setParameter("publicKey", publicKey).setParameter("counter", result.getSignatureCount())
							.executeUpdate();

					int updated = db
							.createNativeQuery("UPDATE admin_passkey_setup_state "
									+ "SET consumed_at = CURRENT_TIMESTAMP " + "WHERE id = 1 AND consumed_at IS NULL")
							.executeUpdate();

					if (updated != 1) {
						throw new IllegalStateException("Setup state could not be consumed");
					}

					tx.commit();

				} catch (Exception e) {
					if (tx.isActive()) {
						tx.rollback();
					}

					throw e;
				}
			}

			// 8. Invalidate the pending session after successful enrollment.
			httpSession.invalidate();

			writeJson(response, HttpServletResponse.SC_OK,
					"{\"registered\":true," + "\"message\":\"PASSKEY_REGISTERED_LOGIN_AGAIN\"}");

		} catch (Exception e) {
			/*
			 * Keep internal exception details in server logs only. Never return stack
			 * traces or database details to the browser.
			 */
			getServletContext().log("Admin passkey registration verification failed.", e);

			writeJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"PASSKEY_REGISTRATION_FAILED\"}");
		}
	}

	@Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        applySecurityHeaders(response);
        response.setHeader("Allow", "POST");
        response.setStatus(
                HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }
}