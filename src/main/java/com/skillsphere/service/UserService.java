
package com.skillsphere.service;

import com.skillsphere.dao.UserDAO;
import com.skillsphere.model.User;

import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class UserService {

	private final UserDAO userDAO = new UserDAO();

	// =========================
	// USER REGISTRATION
	// =========================
	public String registerUser(User user) {

		if (user == null) {
			return "MISSING_FIELDS";
		}

		String name = user.getFullName();
		String email = user.getEmail();
		String password = user.getPassword();
		String role = user.getRole();

		// Validate name
		if (name == null || name.trim().isEmpty()) {
			return "NAME_REQUIRED";
		}

		name = name.trim();

		if (name.length() > 100) {
			return "INVALID_FIELDS";
		}

		// Validate email
		if (email == null || email.trim().isEmpty()) {
			return "INVALID_EMAIL";
		}

		email = email.trim().toLowerCase(Locale.ROOT);

		if (email.length() > 254 || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
			return "INVALID_EMAIL";
		}

		// Validate password for BCrypt's 72-byte limit
		if (password == null || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
			return "WEAK_PASSWORD";
		}

		// Normalize and validate role
		if (role == null) {
			return "INVALID_ROLE";
		}

		role = role.trim().toUpperCase(Locale.ROOT);

		if (!"CUSTOMER".equals(role) && !"FREELANCER".equals(role)) {
			return "INVALID_ROLE";
		}

		// Normalize values before saving
		user.setFullName(name);
		user.setEmail(email);
		user.setRole(role);

		try {
			// Check whether email is already registered
			User existingUser = userDAO.findByEmail(email);

			if (existingUser != null) {
				return "EMAIL_EXISTS";
			}

			// Hash the password before storing it
			String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt(12));

			user.setPassword(hashedPassword);

			// Save user in the database
			boolean saved = userDAO.registerUser(user);

			if (saved) {
				System.out.println("UserService: Registration successful.");
				return "SUCCESS";
			}

			return "REGISTRATION_FAILED";

		} catch (Exception e) {
			System.err.println("UserService: Registration failed.");
			e.printStackTrace();

			return "REGISTRATION_FAILED";
		}
	}

	// =========================
	// USER LOGIN AUTHENTICATION
	// =========================
	public User authenticateUser(String email, String password) {

		if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
			return null;
		}

		try {
			email = email.trim().toLowerCase(Locale.ROOT);

			// Find registered user
			User user = userDAO.findByEmail(email);

			if (user == null || user.getPassword() == null) {
				return null;
			}

			// Verify password against the BCrypt hash
			boolean passwordMatches;

			try {
				passwordMatches = BCrypt.checkpw(password, user.getPassword());
			} catch (IllegalArgumentException e) {
				// Invalid or malformed stored BCrypt hash
				return null;
			}

			if (passwordMatches) {
				System.out.println("UserService: Authentication successful.");
				return user;
			}

			return null;

		} catch (Exception e) {
			System.err.println("UserService: Login authentication failed.");
			e.printStackTrace();

			return null;
		}
	}
}
