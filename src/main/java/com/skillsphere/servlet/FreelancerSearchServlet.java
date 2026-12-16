package com.skillsphere.servlet;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.Session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/freelancers")
public class FreelancerSearchServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String q = request.getParameter("q");
        String city = request.getParameter("city");
        String category = request.getParameter("category");

        if (q == null) q = "";
        if (city == null) city = "";
        if (category == null) category = "";

        q = q.trim();
        city = city.trim();
        category = category.trim();

        if (q.length() > 100 || city.length() > 100 || category.length() > 100) {
            response.setStatus(400);
            mapper.writeValue(response.getWriter(),
                Map.of("message", "Search filters must be 100 characters or fewer."));
            return;
        }

        List<Map<String, Object>> results = new ArrayList<>();

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            final String searchText = "%" + q.toLowerCase() + "%";
            final String searchCity = "%" + city.toLowerCase() + "%";
            final String searchCategory = "%" + category.toLowerCase() + "%";

            session.doWork(connection -> {
                String sql =
                    "SELECT DISTINCT u.user_id, u.full_name, u.city, " +
                    "s.service_id, s.title, s.category, s.description, s.price " +
                    "FROM users u " +
                    "LEFT JOIN services s ON s.freelancer_id = u.user_id " +
                    "AND s.status = 'ACTIVE' " +
                    "WHERE UPPER(u.role) = 'FREELANCER' " +
                    "AND (? = '%%' OR LOWER(u.full_name) LIKE ?) " +
                    "AND (? = '%%' OR LOWER(COALESCE(u.city, '')) LIKE ?) " +
                    "AND (? = '%%' OR LOWER(COALESCE(s.category, '')) LIKE ?) " +
                    "ORDER BY u.full_name, s.title";

                try (java.sql.PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setString(1, searchText);
                    ps.setString(2, searchText);
                    ps.setString(3, searchCity);
                    ps.setString(4, searchCity);
                    ps.setString(5, searchCategory);
                    ps.setString(6, searchCategory);

                    try (java.sql.ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> item = new LinkedHashMap<>();
                            item.put("freelancerId", rs.getInt("user_id"));
                            item.put("name", rs.getString("full_name"));
                            item.put("city", rs.getString("city"));

                            int serviceId = rs.getInt("service_id");
                            item.put("serviceId",
                                rs.wasNull() ? null : serviceId);

                            item.put("serviceTitle", rs.getString("title"));
                            item.put("category", rs.getString("category"));
                            item.put("description", rs.getString("description"));
                            item.put("price", rs.getBigDecimal("price"));

                            results.add(item);
                        }
                    }
                }
            });

            mapper.writeValue(response.getWriter(), results);

        } catch (Exception e) {
            getServletContext().log("Unable to search freelancers", e);
            response.setStatus(500);
            mapper.writeValue(response.getWriter(),
                Map.of("message", "Unable to search freelancers."));
        }
    }
}