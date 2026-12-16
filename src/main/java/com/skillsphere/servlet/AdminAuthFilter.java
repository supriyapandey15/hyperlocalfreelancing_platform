
package com.skillsphere.servlet;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebFilter(urlPatterns = { "/admin-dashboard.html", "/admin-dashboard", "/admin-users.html", "/admin-jobs.html",
		"/admin-applications.html", "/admin-users", "/admin-jobs", "/admin-applications", "/admin-session",
		"/admin-stats" })
public class AdminAuthFilter implements Filter {

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {

		HttpServletRequest req = (HttpServletRequest) request;
		HttpServletResponse res = (HttpServletResponse) response;

		res.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
		res.setHeader("Pragma", "no-cache");
		res.setHeader("X-Content-Type-Options", "nosniff");
		res.setHeader("X-Frame-Options", "DENY");

		HttpSession session = req.getSession(false);

		boolean authenticated = session != null && session.getAttribute("adminId") != null
				&& "ADMIN".equals(session.getAttribute("adminRole"))
				&& Boolean.TRUE.equals(session.getAttribute("adminAuthenticationComplete"));

		if (!authenticated) {

			String uri = req.getRequestURI();
			String contextPath = req.getContextPath();
			String path = uri.substring(contextPath.length());

			// API requests receive JSON instead of a login-page redirect.
			if ("/admin-session".equals(path) || "/admin-stats".equals(path)) {

				res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
				res.setContentType("application/json");
				res.setCharacterEncoding("UTF-8");

				res.getWriter().write("{\"authenticated\":false," + "\"message\":\"Authentication required\"}");

			} else {
				res.sendRedirect(req.getContextPath() + "/admin-login.html");
			}

			return;
		}

		chain.doFilter(request, response);
	}
}
