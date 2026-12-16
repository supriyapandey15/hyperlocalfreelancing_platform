
package com.skillsphere.servlet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.mindrot.jbcrypt.BCrypt;

import com.skillsphere.dao.PasswordResetDAO;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/reset-password")
public class ResetPasswordServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final PasswordResetDAO resetDAO = new PasswordResetDAO();

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {

		request.setCharacterEncoding("UTF-8");
		response.setContentType("text/plain;charset=UTF-8");
		response.setHeader("Cache-Control", "no-store");

		String token = request.getParameter("token");
		String password = request.getParameter("password");
		String confirmPassword = request.getParameter("confirmPassword");

		if (token == null || token.isBlank() || password == null || confirmPassword == null) {
			response.setStatus(400);
			response.getWriter().write("MISSING_FIELDS");
			return;
		}

		if (!password.equals(confirmPassword)) {
			response.setStatus(400);
			response.getWriter().write("PASSWORD_MISMATCH");
			return;
		}

		if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
			response.setStatus(400);
			response.getWriter().write("WEAK_PASSWORD");
			return;
		}

		try {
			String tokenHash = sha256(token);

			// Reject expired, used, or unknown tokens before hashing.
			if (resetDAO.findValidToken(tokenHash) == null) {
				response.setStatus(400);
				response.getWriter().write("INVALID_OR_EXPIRED_TOKEN");
				return;
			}

			String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt(12));

			boolean updated = resetDAO.resetPassword(tokenHash, passwordHash);

			if (!updated) {
				response.setStatus(400);
				response.getWriter().write("INVALID_OR_EXPIRED_TOKEN");
				return;
			}

			response.setStatus(200);
			response.getWriter().write("PASSWORD_RESET_SUCCESS");

		} catch (Exception e) {
			getServletContext().log("Password reset failed.", e);

			response.setStatus(500);
			response.getWriter().write("RESET_FAILED");
		}
	}

	private String sha256(String value) throws Exception {
		byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));

		return HexFormat.of().formatHex(digest);
	}
}
