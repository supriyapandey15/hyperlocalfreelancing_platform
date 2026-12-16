
package com.skillsphere.controller;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebFilter(urlPatterns = {"/admin/*", "/api/admin/*"})
public class AdminFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doFilter(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        HttpSession session = request.getSession(false);

        boolean isAdmin = session != null
                && session.getAttribute("adminId") != null
                && "ADMIN".equals(session.getAttribute("adminRole"));

        if (!isAdmin) {
            String contextPath = request.getContextPath();
            String path = request.getRequestURI()
                    .substring(contextPath.length());

            if (path.startsWith("/api/")) {
                response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "Administrator access required."
                );
            } else {
                response.sendRedirect(contextPath + "/admin-login.html");
            }
            return;
        }

        response.setHeader("Cache-Control", "no-store");
        chain.doFilter(request, response);
    }
}
