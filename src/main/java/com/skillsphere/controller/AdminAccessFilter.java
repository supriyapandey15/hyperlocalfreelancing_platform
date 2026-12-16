
package com.skillsphere.controller;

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

@WebFilter(urlPatterns = {
    "/admin-dashboard.html",
    "/admin-users.html",
    "/admin-jobs.html",
    "/admin-applications.html",
    "/admin-stats",
    "/admin-session"
})
public class AdminAccessFilter implements Filter {

    private static final String ADMIN_ROLE = "ADMIN";

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest =
                (HttpServletRequest) request;

        HttpServletResponse httpResponse =
                (HttpServletResponse) response;

        httpResponse.setHeader(
                "Cache-Control",
                "no-store, no-cache, must-revalidate"
        );

        HttpSession session = httpRequest.getSession(false);

        boolean authenticatedAdmin =
                session != null
                && session.getAttribute("adminId") != null
                && ADMIN_ROLE.equals(
                    session.getAttribute("adminRole")
                );

        if (!authenticatedAdmin) {
            if (session != null
                    && session.getAttribute("userId") != null) {

                httpResponse.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Access denied. Admin privileges are required."
                );

            } else {
                httpResponse.sendRedirect(
                    httpRequest.getContextPath()
                    + "/admin-login.html"
                );
            }

            return;
        }

        chain.doFilter(request, response);
    }
}
