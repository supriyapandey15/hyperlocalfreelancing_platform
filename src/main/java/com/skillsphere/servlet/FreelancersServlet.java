
package com.skillsphere.servlet;

import com.skillsphere.util.HibernateUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.hibernate.Session;
import org.hibernate.query.Query;

import java.io.IOException;
import java.util.List;

@WebServlet("/freelancer-profile")
public class FreelancersServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession httpSession = request.getSession(false);

        if (httpSession == null
                || httpSession.getAttribute("userId") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                "{\"error\":\"Please log in first.\"}");
            return;
        }

        String role = String.valueOf(
                httpSession.getAttribute("userRole"));

        if (!"CUSTOMER".equalsIgnoreCase(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                "{\"error\":\"Only customers can search freelancers.\"}");
            return;
        }

        String skill = request.getParameter("skill");
        String city = request.getParameter("city");

        if (skill == null) skill = "";
        if (city == null) city = "";

        String hql =
            "select u.userId, u.fullName, u.city, " +
            "p.skills, p.experienceYears, p.bio, p.hourlyRate " +
            "from User u, FreelancerProfile p " +
            "where u.userId = p.userId " +
            "and upper(u.role) = 'FREELANCER' " +
            "and lower(p.skills) like :skill " +
            "and lower(coalesce(u.city, '')) like :city " +
            "order by u.fullName";

        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            Query<Object[]> query = session.createQuery(
                    hql, Object[].class);

            query.setParameter("skill",
                    "%" + skill.trim().toLowerCase() + "%");
            query.setParameter("city",
                    "%" + city.trim().toLowerCase() + "%");

            List<Object[]> results = query.getResultList();

            StringBuilder json = new StringBuilder("[");
            boolean first = true;

            for (Object[] row : results) {
                if (!first) json.append(",");
                first = false;

                json.append("{")
                    .append("\"userId\":").append(row[0]).append(",")
                    .append("\"name\":").append(toJson(row[1])).append(",")
                    .append("\"city\":").append(toJson(row[2])).append(",")
                    .append("\"skills\":").append(toJson(row[3])).append(",")
                    .append("\"experienceYears\":").append(
                            row[4] == null ? 0 : row[4]).append(",")
                    .append("\"bio\":").append(toJson(row[5])).append(",")
                    .append("\"hourlyRate\":").append(
                            row[6] == null ? "null" : row[6]).append("}");
            }

            json.append("]");
            response.getWriter().write(json.toString());

        } catch (Exception e) {
            getServletContext().log(
                    "Freelancer search failed", e);
            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                "{\"error\":\"Unable to search freelancers.\"}");
        }
    }

    private String toJson(Object value) {
        if (value == null) return "null";

        String s = String.valueOf(value);
        s = s.replace("\\", "\\\\")
             .replace("\"", "\\\"")
             .replace("\n", "\\n")
             .replace("\r", "\\r")
             .replace("\t", "\\t");

        return "\"" + s + "\"";
    }
}
