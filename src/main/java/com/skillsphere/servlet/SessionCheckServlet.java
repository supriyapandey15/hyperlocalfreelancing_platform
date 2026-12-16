
package com.skillsphere.servlet;

import com.skillsphere.dao.UserDAO;
import com.skillsphere.model.User;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/session-check")
public class SessionCheckServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private UserDAO userDAO;

	@Override
	public void init() {
		userDAO = new UserDAO();
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {

		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store");

		HttpSession session = request.getSession(false);

		if (session == null || session.getAttribute("userId") == null || session.getAttribute("userRole") == null) {

			sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Not logged in");
			return;
		}

		Object userIdObject = session.getAttribute("userId");
		Object roleObject = session.getAttribute("userRole");

		String sessionRole = roleObject.toString();

		// Allow only registered Customer and Freelancer accounts.
		if (!"CUSTOMER".equals(sessionRole) && !"FREELANCER".equals(sessionRole)) {

			sendError(response, HttpServletResponse.SC_FORBIDDEN, "Invalid user role");
			return;
		}

		try {
			Integer userId = Integer.valueOf(userIdObject.toString());

			User user = userDAO.findById(userId);

			if (user == null) {
				session.invalidate();

				sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "User not found");
				return;
			}

			// Verify that the session role matches the database role.
			if (!sessionRole.equals(user.getRole())) {
				session.invalidate();

				sendError(response, HttpServletResponse.SC_FORBIDDEN, "User role mismatch");
				return;
			}

			StringBuilder json = new StringBuilder();

			json.append("{");
			json.append("\"name\":\"").append(jsonEscape(user.getFullName())).append("\",");
			json.append("\"email\":\"").append(jsonEscape(user.getEmail())).append("\",");
			json.append("\"city\":\"").append(jsonEscape(user.getCity())).append("\",");
			json.append("\"role\":\"").append(jsonEscape(user.getRole())).append("\"");
			json.append("}");

			response.getWriter().write(json.toString());

		} catch (NumberFormatException e) {
			session.invalidate();

			sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid session");

		} catch (RuntimeException e) {
			getServletContext().log("Session validation failed.", e);

			sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to verify session");
		}
	}

	private void sendError(HttpServletResponse response, int status, String message) throws IOException {

		response.setStatus(status);
		response.getWriter().write("{\"error\":\"" + jsonEscape(message) + "\"}");
	}

	private String jsonEscape(String value) {
		if (value == null) {
			return "";
		}

		return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t",
				"\\t");
	}
}
