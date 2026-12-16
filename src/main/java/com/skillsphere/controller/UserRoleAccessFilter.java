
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
    "/customer-dashboard.html",
    "/freelancer-dashboard.html",
    "/find-jobs.html",
    "/my-applications"
})
public class UserRoleAccessFilter implements Filter {

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        res.setHeader("Cache-Control", "no-store");

        HttpSession session = req.getSession(false);

        if (session == null || session.getAttribute("userId") == null) {
            res.sendRedirect(req.getContextPath() + "/login.html");
            return;
        }

        String role = String.valueOf(session.getAttribute("userRole"))
                .toUpperCase();

        String path = req.getRequestURI()
                .substring(req.getContextPath().length());

        boolean allowed =
                ("/customer-dashboard.html".equals(path)
                        && "CUSTOMER".equals(role))
                || (("/freelancer-dashboard.html".equals(path)
                        || "/find-jobs.html".equals(path)
                        || "/my-applications".equals(path))
                        && "FREELANCER".equals(role));

        if (!allowed) {
            res.sendError(
                HttpServletResponse.SC_FORBIDDEN,
                "You are not authorized to access this page."
            );
            return;
        }

        chain.doFilter(request, response);
    }
}
