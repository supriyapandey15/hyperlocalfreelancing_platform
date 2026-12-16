
package com.skillsphere.servlet;

import java.io.IOException;
import java.math.BigDecimal;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.skillsphere.model.Job;
import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/post-job")
public class JobPostingServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws IOException {

        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");

        // 1. Verify that a customer is logged in.
        HttpSession httpSession = request.getSession(false);

        if (httpSession == null
                || !(httpSession.getAttribute("userId") instanceof Number)
                || !"CUSTOMER".equalsIgnoreCase(
                    String.valueOf(httpSession.getAttribute("userRole")))) {

            sendJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "{\"error\":\"CUSTOMER_LOGIN_REQUIRED\"}");
            return;
        }

        Number loggedInUserId =
                (Number) httpSession.getAttribute("userId");

        // 2. Read form fields.
        String title = trim(request.getParameter("title"));
        String category = trim(request.getParameter("category"));
        String description = trim(request.getParameter("description"));
        String location = trim(request.getParameter("location"));
        String budgetText = trim(request.getParameter("budget"));

        // 3. Validate required fields.
        if (title == null || title.isEmpty()
                || category == null || category.isEmpty()
                || description == null || description.isEmpty()
                || location == null || location.isEmpty()
                || budgetText == null || budgetText.isEmpty()) {

            sendJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\":\"ALL_FIELDS_REQUIRED\"}");
            return;
        }

        if (title.length() > 150
                || category.length() > 100
                || location.length() > 150) {

            sendJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\":\"FIELD_LENGTH_EXCEEDED\"}");
            return;
        }

        // 4. Validate budget.
        BigDecimal budget;

        try {
            budget = new BigDecimal(budgetText);

            if (budget.compareTo(BigDecimal.ZERO) <= 0
                    || budget.scale() > 2
                    || budget.precision() > 10) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            sendJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\":\"INVALID_BUDGET\"}");
            return;
        }

        // 5. Create and save the job using Hibernate.
        Transaction transaction = null;

        try (Session session =
                HibernateUtil.getSessionFactory().openSession()) {

            transaction = session.beginTransaction();

            Job job = new Job();
            job.setTitle(title);
            job.setCategory(category);
            job.setDescription(description);
            job.setLocation(location);
            job.setBudget(budget);
            job.setPostedBy(loggedInUserId.intValue());
            job.setStatus("OPEN");

            session.persist(job);
            session.flush();

            Integer savedJobId = job.getJobId();

            transaction.commit();

            sendJson(response, HttpServletResponse.SC_CREATED,
                    "{\"message\":\"JOB_POSTED_SUCCESSFULLY\","
                    + "\"jobId\":" + savedJobId + "}");

        } catch (Exception e) {

            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }

            getServletContext().log("Could not post job.", e);

            sendJson(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "{\"error\":\"JOB_POST_FAILED\"}");
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private void sendJson(HttpServletResponse response,
                          int status, String body) throws IOException {

        response.setStatus(status);
        response.getWriter().write(body);
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                "Use POST to create a job.");
    }
}
