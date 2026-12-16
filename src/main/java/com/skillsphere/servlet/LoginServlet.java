
package com.skillsphere.servlet;

import java.io.IOException;
import java.util.Locale;

import org.mindrot.jbcrypt.BCrypt;

import com.skillsphere.dao.UserDAO;
import com.skillsphere.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private UserDAO userDAO;

	@Override
	public void init() throws ServletException {
		userDAO = new UserDAO();
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");
		response.setContentType("text/plain");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store");

		String email = request.getParameter("email");
		String password = request.getParameter("password");
		String requestedRole = request.getParameter("role");

		if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
			sendResult(response, 400, "MISSING_FIELDS");
			return;
		}

		if (requestedRole == null) {
			sendResult(response, 400, "INVALID_ROLE");
			return;
		}

		email = email.trim().toLowerCase(Locale.ROOT);
		requestedRole = requestedRole.trim().toUpperCase(Locale.ROOT);

		if (!"CUSTOMER".equals(requestedRole) && !"FREELANCER".equals(requestedRole)) {
			sendResult(response, 400, "INVALID_ROLE");
			return;
		}

		try {
			User user = userDAO.findByEmail(email);

			if (user == null || user.getPassword() == null) {
				sendResult(response, 401, "INVALID_CREDENTIALS");
				return;
			}

			boolean passwordMatches;

			try {
				passwordMatches = BCrypt.checkpw(password, user.getPassword());
			} catch (IllegalArgumentException e) {
				passwordMatches = false;
			}

			if (!passwordMatches) {
				sendResult(response, 401, "INVALID_CREDENTIALS");
				return;
			}

			String actualRole = user.getRole();

			if (actualRole == null || !requestedRole.equalsIgnoreCase(actualRole.trim())) {
				sendResult(response, 403, "ROLE_MISMATCH");
				return;
			}

			// Prevent session fixation.
			HttpSession oldSession = request.getSession(false);

			if (oldSession != null) {
				oldSession.invalidate();
			}

			HttpSession session = request.getSession(true);

			session.setAttribute("userId", user.getUserId());
			session.setAttribute("userName", user.getFullName());
			session.setAttribute("userEmail", user.getEmail());
			session.setAttribute("userRole", actualRole.toUpperCase(Locale.ROOT));

			session.setMaxInactiveInterval(30 * 60);

			if ("CUSTOMER".equals(requestedRole)) {
				sendResult(response, 200, "CUSTOMER_LOGIN_SUCCESS");
			} else {
				sendResult(response, 200, "FREELANCER_LOGIN_SUCCESS");
			}

		} catch (Exception e) {
			getServletContext().log("Error while processing user login.", e);

			if (!response.isCommitted()) {
				sendResult(response, 500, "LOGIN_SERVER_ERROR");
			}
		}
	}

	private void sendResult(HttpServletResponse response, int status, String result) throws IOException {

		response.setStatus(status);
		response.getWriter().write(result);
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {

		response.setHeader("Allow", "POST");
		response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "Please submit the login form using POST.");
	}
}
