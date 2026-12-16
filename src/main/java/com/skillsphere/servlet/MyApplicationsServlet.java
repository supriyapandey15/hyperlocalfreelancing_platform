
package com.skillsphere.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.hibernate.Session;

import com.skillsphere.model.Job;
import com.skillsphere.model.JobApplication;
import com.skillsphere.util.HibernateUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/my-applications")
public class MyApplicationsServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {

		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");

		HttpSession httpSession = request.getSession(false);

		if (httpSession == null || httpSession.getAttribute("userId") == null) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.getWriter().write("{\"error\":\"LOGIN_REQUIRED\"}");
			return;
		}

		Object roleObject = httpSession.getAttribute("userRole");

		if (roleObject == null || !"FREELANCER".equalsIgnoreCase(roleObject.toString())) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			response.getWriter().write("{\"error\":\"FREELANCER_ACCESS_ONLY\"}");
			return;
		}

		int freelancerId;

		try {
			freelancerId = Integer.parseInt(httpSession.getAttribute("userId").toString());
		} catch (NumberFormatException e) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.getWriter().write("{\"error\":\"INVALID_SESSION\"}");
			return;
		}

		String hql = "SELECT a.applicationId, j.jobId, j.title, " + "j.category, j.location, j.budget, "
				+ "a.status, a.appliedAt " + "FROM JobApplication a, Job j " + "WHERE a.jobId = j.jobId "
				+ "AND a.freelancerId = :freelancerId " + "ORDER BY a.appliedAt DESC";

		try (Session session = HibernateUtil.getSessionFactory().openSession()) {

			List<Object[]> rows = session.createQuery(hql, Object[].class).setParameter("freelancerId", freelancerId)
					.getResultList();

			StringBuilder json = new StringBuilder("[");
			boolean first = true;

			for (Object[] row : rows) {
				if (!first) {
					json.append(",");
				}
				first = false;

				json.append("{").append("\"applicationId\":").append(row[0]).append(",").append("\"jobId\":")
						.append(row[1]).append(",").append("\"title\":\"").append(escape(row[2])).append("\",")
						.append("\"category\":\"").append(escape(row[3])).append("\",").append("\"location\":\"")
						.append(escape(row[4])).append("\",").append("\"budget\":\"").append(escape(row[5]))
						.append("\",").append("\"status\":\"").append(escape(row[6])).append("\",")
						.append("\"appliedAt\":\"").append(escape(row[7])).append("\"").append("}");
			}

			json.append("]");
			response.getWriter().write(json.toString());

		} catch (Exception e) {
			getServletContext().log("Failed to load freelancer applications", e);

			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.getWriter().write("{\"error\":\"SERVER_ERROR\"}");
		}
	}

	private String escape(Object value) {
		if (value == null) {
			return "";
		}

		String s = value.toString();

		return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t",
				"\\t");
	}
}
