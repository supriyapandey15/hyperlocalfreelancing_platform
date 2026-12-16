
package com.skillsphere.controller;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/admin-session")
public class AdminSessionServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private final ObjectMapper mapper = new ObjectMapper();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store");

		Map<String, Object> result = new LinkedHashMap<>();
		HttpSession session = request.getSession(false);

		boolean authenticated = session != null
				&& Boolean.TRUE.equals(session.getAttribute("adminAuthenticationComplete"))
				&& "ADMIN".equals(String.valueOf(session.getAttribute("adminRole")))
				&& session.getAttribute("adminId") != null;

		if (!authenticated) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			result.put("authenticated", false);
			result.put("message", "Admin login required");
			mapper.writeValue(response.getWriter(), result);
			return;
		}

		Object nameObject = session.getAttribute("adminName");

		if (nameObject == null) {
			nameObject = session.getAttribute("pendingAdminName");
		}

		String name = nameObject == null ? "Administrator" : nameObject.toString();

		response.setStatus(HttpServletResponse.SC_OK);

		result.put("authenticated", true);
		result.put("role", "ADMIN");
		result.put("name", name);

		mapper.writeValue(response.getWriter(), result);
	}
}
