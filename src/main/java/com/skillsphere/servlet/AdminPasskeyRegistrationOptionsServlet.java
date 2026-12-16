
package com.skillsphere.servlet;

import com.skillsphere.util.HibernateUtil;
import com.skillsphere.util.WebAuthnConfig;
import com.yubico.webauthn.StartRegistrationOptions;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import com.yubico.webauthn.data.UserIdentity;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.hibernate.Session;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@WebServlet("/admin-passkey-registration-options")
public class AdminPasskeyRegistrationOptionsServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private void noCache(HttpServletResponse response) {
		response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setHeader("X-Content-Type-Options", "nosniff");
	}

	private boolean isExpectedOrigin(HttpServletRequest request) {
		String origin = request.getHeader("Origin");
		return "http://localhost:8080".equals(origin);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		noCache(response);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");

		if (!isExpectedOrigin(request)) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			response.getWriter().write("{\"error\":\"INVALID_ORIGIN\"}");
			return;
		}

		HttpSession httpSession = request.getSession(false);

		if (httpSession == null || httpSession.getAttribute("pendingAdminId") == null
				|| httpSession.getAttribute("pendingAdminUsername") == null
				|| !Boolean.TRUE.equals(httpSession.getAttribute("adminPasskeyEnrollmentAuthorized"))
				|| Boolean.TRUE.equals(httpSession.getAttribute("adminAuthenticationComplete"))) {

			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.getWriter().write("{\"error\":\"ENROLLMENT_NOT_AUTHORIZED\"}");
			return;
		}

		// Only allow initial enrollment while setup remains unused.
		try (Session db = HibernateUtil.getSessionFactory().openSession()) {

			Object stateResult = db
					.createNativeQuery("SELECT s.consumed_at, " + "(SELECT COUNT(*) FROM admin_passkey_credentials) "
							+ "FROM admin_passkey_setup_state s WHERE s.id = 1")
					.uniqueResult();

			if (!(stateResult instanceof Object[])) {
				response.setStatus(HttpServletResponse.SC_CONFLICT);
				response.getWriter().write("{\"error\":\"SETUP_STATE_UNAVAILABLE\"}");
				return;
			}

			Object[] state = (Object[]) stateResult;

			if (state[0] != null || ((Number) state[1]).longValue() > 0) {
				response.setStatus(HttpServletResponse.SC_CONFLICT);
				response.getWriter().write("{\"error\":\"ENROLLMENT_CLOSED\"}");
				return;
			}

			Object adminIdObject = httpSession.getAttribute("pendingAdminId");
			Object usernameObject = httpSession.getAttribute("pendingAdminUsername");
			Object fullNameObject = httpSession.getAttribute("pendingAdminName");

			int adminId = Integer.parseInt(adminIdObject.toString());
			String username = usernameObject.toString();
			String displayName = fullNameObject == null ? username : fullNameObject.toString();

			// Must match the user-handle encoding used by
			// AdminPasskeyCredentialRepository.
			ByteArray userHandle = new ByteArray(Integer.toString(adminId).getBytes(StandardCharsets.UTF_8));

			UserIdentity user = UserIdentity.builder().name(username).displayName(displayName).id(userHandle).build();

			PublicKeyCredentialCreationOptions options = WebAuthnConfig.getRelyingParty()
					.startRegistration(StartRegistrationOptions.builder().user(user)
							.authenticatorSelection(com.yubico.webauthn.data.AuthenticatorSelectionCriteria.builder()
									.userVerification(com.yubico.webauthn.data.UserVerificationRequirement.REQUIRED)
									.build())
							.build());

			// Keep the exact options server-side for response verification.
			httpSession.setAttribute("pendingPasskeyRegistrationOptions", options);

			response.setStatus(HttpServletResponse.SC_OK);
			response.getWriter().write(options.toCredentialsCreateJson());

		} catch (Exception e) {
			getServletContext().log("Could not create passkey registration options.", e);

			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.getWriter().write("{\"error\":\"REGISTRATION_OPTIONS_FAILED\"}");
		}
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		noCache(response);
		response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
	}
}
