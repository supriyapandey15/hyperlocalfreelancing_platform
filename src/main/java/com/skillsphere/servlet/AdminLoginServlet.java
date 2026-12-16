
package com.skillsphere.servlet;

import java.io.IOException;
import java.util.Locale;

import org.mindrot.jbcrypt.BCrypt;

import com.skillsphere.dao.AdminDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/admin-login")
public class AdminLoginServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private AdminDAO adminDAO;

	@Override
	public void init() throws ServletException {
		adminDAO = new AdminDAO();
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");
		response.setContentType("text/plain");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store");
		response.setHeader("X-Content-Type-Options", "nosniff");

		String username = request.getParameter("username");
		String password = request.getParameter("password");

		if (username == null || password == null || username.trim().isEmpty() || password.isEmpty()) {

			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			response.getWriter().write("MISSING_FIELDS");
			return;
		}

		Object[] admin;

		try {
			admin = adminDAO.findByUsername(username.trim().toLowerCase(Locale.ROOT));
		} catch (RuntimeException e) {
			getServletContext().log("Admin database lookup failed.", e);

			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.getWriter().write("SERVER_ERROR");
			return;
		}

		getServletContext().log("Admin username lookup: " + (admin == null ? "NO MATCH" : "MATCH FOUND"));

		if (admin == null || admin.length < 5) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.getWriter().write("INVALID_CREDENTIALS");
			return;
		}

		String storedHash = String.valueOf(admin[4]);
		boolean passwordMatches = false;

		try {
			boolean isBCryptHash = storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$")
					|| storedHash.startsWith("$2y$");

			if (isBCryptHash) {
				passwordMatches = BCrypt.checkpw(password, storedHash);
			}
		} catch (IllegalArgumentException e) {
			passwordMatches = false;
		}

		if (!passwordMatches) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.getWriter().write("INVALID_CREDENTIALS");
			return;
		}

		/*
		 * STEP 1 SUCCEEDED.
		 *
		 * Do not set adminRole here. Do not set adminAuthenticationComplete to true. A
		 * valid passkey must be verified before granting admin access.
		 */

		HttpSession oldSession = request.getSession(false);

		if (oldSession != null) {
			oldSession.invalidate();
		}

		HttpSession session = request.getSession(true);

		session.setAttribute("pendingAdminId", ((Number) admin[0]).intValue());
		session.setAttribute("pendingAdminUsername", admin[1].toString());
		session.setAttribute("pendingAdminName", admin[2].toString());
		session.setAttribute("pendingAdminEmail", admin[3].toString());

		session.setAttribute("adminAuthenticationComplete", Boolean.FALSE);

		// Give the administrator five minutes to complete step 2.
		session.setMaxInactiveInterval(5 * 60);

		response.setStatus(HttpServletResponse.SC_OK);
		response.getWriter().write("PASSWORD_VERIFIED");
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {

		response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
	}
}
