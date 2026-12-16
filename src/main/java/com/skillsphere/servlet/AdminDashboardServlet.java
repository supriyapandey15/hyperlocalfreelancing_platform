
package com.skillsphere.servlet;

import java.io.IOException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/admin-dashboard")
public class AdminDashboardServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        HttpSession session = request.getSession(false);

        if (session == null ||
                session.getAttribute("adminId") == null ||
                !"ADMIN".equals(session.getAttribute("adminRole"))) {

            response.sendRedirect(
                request.getContextPath() + "/admin-login.html");
            return;
        }

        response.sendRedirect(
            request.getContextPath() + "/admin-dashboard.html");
    }
}
