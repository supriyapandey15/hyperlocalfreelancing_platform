
package com.skillsphere.servlet;

import com.skillsphere.model.User;
import com.skillsphere.service.UserService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private UserService userService;

	@Override
	public void init() throws ServletException {
		userService = new UserService();
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		request.setCharacterEncoding("UTF-8");
		response.setContentType("text/plain");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store");

		String fullName = request.getParameter("fullName");
		String email = request.getParameter("email");
		String password = request.getParameter("password");
		String phone = request.getParameter("phone");
		String city = request.getParameter("city");
		String requestedRole = request.getParameter("role");

		// Validate required fields.
		if (isBlank(fullName) || isBlank(email) || isBlank(password)) {

			send(response, 400, "MISSING_FIELDS");
			return;
		}

		fullName = fullName.trim();
		email = email.trim();

		// Validate name and email lengths.
		if (fullName.length() > 100 || email.length() > 254) {

			send(response, 400, "INVALID_FIELDS");
			return;
		}

		// Validate email format.
		if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {

			send(response, 400, "INVALID_EMAIL");
			return;
		}

		// Validate password.
		if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {

			send(response, 400, "WEAK_PASSWORD");
			return;
		}

		// Allow only Customer and Freelancer registration.
		final String role;

		if ("CUSTOMER".equalsIgnoreCase(requestedRole)) {
			role = "CUSTOMER";
		} else if ("FREELANCER".equalsIgnoreCase(requestedRole)) {
			role = "FREELANCER";
		} else {
			send(response, 400, "INVALID_ROLE");
			return;
		}

		// Create the user object.
		User user = new User();

		user.setFullName(fullName);
		user.setEmail(email);
		user.setPassword(password);
		user.setPhone(isBlank(phone) ? null : phone.trim());
		user.setCity(isBlank(city) ? null : city.trim());
		user.setRole(role);

		try {
			String result = userService.registerUser(user);

			switch (result) {

			case "SUCCESS":
				send(response, 201, "SUCCESS");
				break;

			case "EMAIL_EXISTS":
				send(response, 409, "EMAIL_EXISTS");
				break;

			case "NAME_REQUIRED":
			case "INVALID_EMAIL":
			case "WEAK_PASSWORD":
			case "INVALID_ROLE":
			case "MISSING_FIELDS":
			case "INVALID_FIELDS":
				send(response, 400, result);
				break;

			default:
				getServletContext().log("Registration failed. Service result: " + result);

				send(response, 500, "REGISTRATION_FAILED");
				break;
			}

		} catch (Exception e) {
			getServletContext().log("Unexpected registration error.", e);

			send(response, 500, "REGISTRATION_FAILED");
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private void send(HttpServletResponse response, int status, String message) throws IOException {

		response.setStatus(status);
		response.getWriter().write(message);
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {

		response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "Please submit the registration form.");
	}
}
