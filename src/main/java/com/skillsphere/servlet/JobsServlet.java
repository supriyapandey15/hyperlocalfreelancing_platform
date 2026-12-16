
package com.skillsphere.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.skillsphere.dao.JobApplicationDAO;
import com.skillsphere.dao.JobDAO;
import com.skillsphere.model.Job;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/jobs")
public class JobsServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private JobDAO jobDAO;
	private JobApplicationDAO applicationDAO;

	@Override
	public void init() {
		jobDAO = new JobDAO();
		applicationDAO = new JobApplicationDAO();
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {

		if (!isFreelancer(request)) {
			sendJson(response, HttpServletResponse.SC_UNAUTHORIZED, "{\"error\":\"LOGIN_REQUIRED\"}");
			return;
		}

		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store");

		try {
			String search = request.getParameter("search");
			String category = request.getParameter("category");
			String location = request.getParameter("location");

			List<Job> jobs = jobDAO.findOpenJobs(search, category, location);

			StringBuilder json = new StringBuilder("[");
			boolean first = true;

			for (Job job : jobs) {
				if (!first) {
					json.append(",");
				}
				first = false;

				json.append("{").append("\"jobId\":").append(job.getJobId()).append(",").append("\"title\":")
						.append(jsonString(job.getTitle())).append(",").append("\"category\":")
						.append(jsonString(job.getCategory())).append(",").append("\"description\":")
						.append(jsonString(job.getDescription())).append(",").append("\"location\":")
						.append(jsonString(job.getLocation())).append(",").append("\"budget\":")
						.append(job.getBudget() == null ? "null" : job.getBudget().toPlainString()).append(",")
						.append("\"createdAt\":")
						.append(jsonString(job.getCreatedAt() == null ? "" : job.getCreatedAt().toString()))
						.append("}");
			}

			json.append("]");

			sendJson(response, HttpServletResponse.SC_OK, json.toString());

		} catch (Exception e) {
			getServletContext().log("Could not load jobs.", e);

			sendJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "{\"error\":\"SERVER_ERROR\"}");
		}
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {

		request.setCharacterEncoding("UTF-8");

		if (!isFreelancer(request)) {
			sendJson(response, HttpServletResponse.SC_UNAUTHORIZED, "{\"error\":\"LOGIN_REQUIRED\"}");
			return;
		}

		String jobIdText = request.getParameter("jobId");

		if (jobIdText == null || jobIdText.isBlank()) {
			sendJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"INVALID_JOB_ID\"}");
			return;
		}

		final Integer jobId;

		try {
			jobId = Integer.valueOf(jobIdText);

			if (jobId <= 0) {
				throw new NumberFormatException();
			}
		} catch (NumberFormatException e) {
			sendJson(response, HttpServletResponse.SC_BAD_REQUEST, "{\"error\":\"INVALID_JOB_ID\"}");
			return;
		}

		HttpSession session = request.getSession(false);
		Number userId = (Number) session.getAttribute("userId");

		try {
			Job job = jobDAO.findOpenJobById(jobId);

			if (job == null) {
				sendJson(response, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"JOB_NOT_AVAILABLE\"}");
				return;
			}

			if (applicationDAO.hasApplied(jobId, userId.intValue())) {
				sendJson(response, HttpServletResponse.SC_CONFLICT, "{\"error\":\"ALREADY_APPLIED\"}");
				return;
			}

			boolean saved = applicationDAO.apply(jobId, userId.intValue());

			if (saved) {
				sendJson(response, HttpServletResponse.SC_OK, "{\"message\":\"APPLICATION_SUBMITTED\"}");
			} else {
				// Could be a duplicate request or a database error.
				if (applicationDAO.hasApplied(jobId, userId.intValue())) {
					sendJson(response, HttpServletResponse.SC_CONFLICT, "{\"error\":\"ALREADY_APPLIED\"}");
				} else {
					sendJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
							"{\"error\":\"APPLICATION_FAILED\"}");
				}
			}

		} catch (Exception e) {
			getServletContext().log("Could not submit job application.", e);

			sendJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "{\"error\":\"SERVER_ERROR\"}");
		}
	}

	private boolean isFreelancer(HttpServletRequest request) {
		HttpSession session = request.getSession(false);

		if (session == null) {
			return false;
		}

		Object userId = session.getAttribute("userId");
		Object role = session.getAttribute("userRole");

		return userId instanceof Number && role instanceof String && "FREELANCER".equalsIgnoreCase((String) role);
	}

	private void sendJson(HttpServletResponse response, int status, String body) throws IOException {

		response.setStatus(status);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store");
		response.getWriter().write(body);
	}

	private String jsonString(String value) {
		if (value == null) {
			return "null";
		}

		StringBuilder escaped = new StringBuilder("\"");

		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);

			switch (c) {
			case '"':
				escaped.append("\\\"");
				break;
			case '\\':
				escaped.append("\\\\");
				break;
			case '\b':
				escaped.append("\\b");
				break;
			case '\f':
				escaped.append("\\f");
				break;
			case '\n':
				escaped.append("\\n");
				break;
			case '\r':
				escaped.append("\\r");
				break;
			case '\t':
				escaped.append("\\t");
				break;
			default:
				if (c < 0x20) {
					escaped.append(String.format("\\u%04x", (int) c));
				} else {
					escaped.append(c);
				}
			}
		}

		return escaped.append('"').toString();
	}

	@Override
	protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {

		response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "PUT is not supported.");
	}

	@Override
	protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {

		response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "DELETE is not supported.");
	}
}
