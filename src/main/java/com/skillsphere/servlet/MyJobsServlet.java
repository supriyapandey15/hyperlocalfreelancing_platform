package com.skillsphere.servlet;

import java.io.IOException;
import java.util.List;

import org.hibernate.Session;

import com.skillsphere.model.Job;
import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/my-jobs")
public class MyJobsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        HttpSession httpSession = request.getSession(false);

        if (httpSession == null
                || !(httpSession.getAttribute("userId") instanceof Number)
                || !"CUSTOMER".equalsIgnoreCase(
                    String.valueOf(httpSession.getAttribute("userRole")))) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"error\":\"LOGIN_REQUIRED\"}");
            return;
        }

        int userId = ((Number) httpSession.getAttribute("userId")).intValue();

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            List<Job> jobs = session.createQuery(
                    "FROM Job j WHERE j.postedBy = :userId ORDER BY j.createdAt DESC",
                    Job.class)
                .setParameter("userId", userId)
                .getResultList();

            StringBuilder json = new StringBuilder("[");
            boolean first = true;

            for (Job job : jobs) {
                if (!first) {
                    json.append(",");
                }

                first = false;

                json.append("{")
                    .append("\"jobId\":").append(job.getJobId()).append(",")
                    .append("\"title\":\"").append(escape(job.getTitle())).append("\",")
                    .append("\"category\":\"").append(escape(job.getCategory())).append("\",")
                    .append("\"location\":\"").append(escape(job.getLocation())).append("\",")
                    .append("\"budget\":\"").append(job.getBudget()).append("\",")
                    .append("\"status\":\"").append(escape(job.getStatus())).append("\"")
                    .append("}");
            }

            json.append("]");
            response.getWriter().write(json.toString());

        } catch (Exception e) {
            getServletContext().log("Unable to load customer jobs.", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\":\"JOBS_LOAD_FAILED\"}");
        }
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }
}