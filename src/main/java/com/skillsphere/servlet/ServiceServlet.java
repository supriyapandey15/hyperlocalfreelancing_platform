
package com.skillsphere.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsphere.dao.ServiceDAO;
import com.skillsphere.model.ServiceListing;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/api/services/*")
public class ServiceServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final ServiceDAO serviceDAO = new ServiceDAO();

	private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

	private Integer getLoggedInUserId(HttpServletRequest request) {
		HttpSession session = request.getSession(false);

		if (session == null) {
			return null;
		}

		Object userId = session.getAttribute("userId");

		if (userId == null) {
			return null;
		}

		try {
			return Integer.valueOf(userId.toString());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private String getUserRole(HttpServletRequest request) {
		HttpSession session = request.getSession(false);

		if (session == null) {
			return null;
		}

		Object role = session.getAttribute("userRole");

		return role == null ? null : role.toString().toUpperCase();
	}

	private void sendJson(HttpServletResponse response, int status, Object data) throws IOException {

		response.setStatus(status);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");

		mapper.writeValue(response.getWriter(), data);
	}

	private boolean requireFreelancer(HttpServletRequest request, HttpServletResponse response) throws IOException {

		Integer userId = getLoggedInUserId(request);
		String role = getUserRole(request);

		if (userId == null || !"FREELANCER".equals(role)) {
			sendJson(response, HttpServletResponse.SC_UNAUTHORIZED, Map.of("error", "Please log in as a freelancer."));
			return false;
		}

		return true;
	}

	// GET /api/services
	// Customers: browse active services.
	// Freelancers: view their own services.
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		Integer userId = getLoggedInUserId(request);
		String role = getUserRole(request);
		String path = request.getPathInfo();

		if (userId == null || role == null) {
			sendJson(response, HttpServletResponse.SC_UNAUTHORIZED, Map.of("error", "Please log in to view services."));
			return;
		}

		// Only the collection endpoint is supported by GET.
		if (path != null && !path.equals("/")) {
			sendJson(response, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", "Invalid service endpoint."));
			return;
		}

		try {
			List<ServiceListing> services;

			if ("CUSTOMER".equals(role)) {
				services = serviceDAO.findAllActive();
			} else if ("FREELANCER".equals(role)) {
				services = serviceDAO.findByFreelancerId(userId);
			} else {
				sendJson(response, HttpServletResponse.SC_FORBIDDEN,
						Map.of("error", "You are not allowed to view services."));
				return;
			}

			sendJson(response, HttpServletResponse.SC_OK, services);

		} catch (Exception e) {
			getServletContext().log("Could not retrieve services", e);

			sendJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
					Map.of("error", "Could not retrieve services."));
		}
	}

	// POST /api/services
	// A freelancer creates a service.
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (!requireFreelancer(request, response)) {
			return;
		}

		Integer freelancerId = getLoggedInUserId(request);

		try {
			ServiceListing service = mapper.readValue(request.getInputStream(), ServiceListing.class);

			if (!validService(service)) {
				sendJson(response, HttpServletResponse.SC_BAD_REQUEST,
						Map.of("error", "Enter a valid title, category, description and price."));
				return;
			}

			service.setServiceId(null);
			service.setFreelancerId(freelancerId);
			service.setStatus("ACTIVE");

			ServiceListing saved = serviceDAO.save(service);

			sendJson(response, HttpServletResponse.SC_CREATED, saved);

		} catch (Exception e) {
			getServletContext().log("Could not create service", e);

			sendJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
					Map.of("error", "Could not save service."));
		}
	}

	// PUT /api/services/{id}
	// A freelancer updates their own service.
	@Override
	protected void doPut(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (!requireFreelancer(request, response)) {
			return;
		}

		Integer freelancerId = getLoggedInUserId(request);
		Integer serviceId = getServiceId(request, response);

		if (serviceId == null) {
			return;
		}

		try {
			ServiceListing existing = serviceDAO.findByIdAndFreelancer(serviceId, freelancerId);

			if (existing == null) {
				sendJson(response, HttpServletResponse.SC_NOT_FOUND, Map.of("error", "Service not found."));
				return;
			}

			ServiceListing input = mapper.readValue(request.getInputStream(), ServiceListing.class);

			if (!validService(input)) {
				sendJson(response, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", "Enter valid service details."));
				return;
			}

			existing.setTitle(input.getTitle().trim());
			existing.setCategory(input.getCategory().trim());
			existing.setDescription(input.getDescription().trim());
			existing.setPrice(input.getPrice());

			serviceDAO.update(existing);

			sendJson(response, HttpServletResponse.SC_OK, existing);

		} catch (Exception e) {
			getServletContext().log("Could not update service", e);

			sendJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
					Map.of("error", "Could not update service."));
		}
	}

	// DELETE /api/services/{id}
	// A freelancer deletes only their own service.
	@Override
	protected void doDelete(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {

		if (!requireFreelancer(request, response)) {
			return;
		}

		Integer freelancerId = getLoggedInUserId(request);
		Integer serviceId = getServiceId(request, response);

		if (serviceId == null) {
			return;
		}

		try {
			boolean deleted = serviceDAO.delete(serviceId, freelancerId);

			if (!deleted) {
				sendJson(response, HttpServletResponse.SC_NOT_FOUND, Map.of("error", "Service not found."));
				return;
			}

			sendJson(response, HttpServletResponse.SC_OK, Map.of("message", "Service deleted successfully."));

		} catch (Exception e) {
			getServletContext().log("Could not delete service", e);

			sendJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
					Map.of("error", "Could not delete service."));
		}
	}

	private Integer getServiceId(HttpServletRequest request, HttpServletResponse response) throws IOException {

		String path = request.getPathInfo();

		if (path == null || !path.matches("/\\d+")) {
			sendJson(response, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", "A valid service ID is required."));
			return null;
		}

		try {
			return Integer.valueOf(path.substring(1));
		} catch (NumberFormatException e) {
			sendJson(response, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", "Invalid service ID."));
			return null;
		}
	}

	private boolean validService(ServiceListing service) {
		if (service == null || service.getTitle() == null || service.getCategory() == null
				|| service.getDescription() == null || service.getPrice() == null) {
			return false;
		}

		String title = service.getTitle().trim();
		String category = service.getCategory().trim();
		String description = service.getDescription().trim();
		BigDecimal price = service.getPrice();

		return !title.isEmpty() && title.length() <= 150 && !category.isEmpty() && category.length() <= 100
				&& !description.isEmpty() && description.length() <= 10000 && price.compareTo(BigDecimal.ZERO) > 0
				&& price.scale() <= 2 && price.precision() <= 10;
	}
}
