
package com.skillsphere.servlet;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsphere.dao.BookingDAO;
import com.skillsphere.dao.NotificationDAO;
import com.skillsphere.dao.ServiceDAO;
import com.skillsphere.model.Booking;
import com.skillsphere.model.ServiceListing;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/api/bookings/*")
public class BookingServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final BookingDAO bookingDAO = new BookingDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    private final ObjectMapper mapper =
            new ObjectMapper().findAndRegisterModules();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        prepareResponse(response);

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("userId") == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Please log in first.");
            return;
        }

        Integer userId = getIntegerAttribute(session, "userId");
        Object roleAttribute = session.getAttribute("userRole");
        String userRole = roleAttribute == null
                ? "" : roleAttribute.toString();

        if (userId == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid user session.");
            return;
        }

        try {
            List<Booking> bookings;

            if ("CUSTOMER".equalsIgnoreCase(userRole)) {
                bookings = bookingDAO.findByCustomerId(userId);
            } else if ("FREELANCER".equalsIgnoreCase(userRole)) {
                bookings = bookingDAO.findByFreelancerId(userId);
            } else {
                sendError(response, HttpServletResponse.SC_FORBIDDEN,
                        "You are not authorized to view bookings.");
                return;
            }

            mapper.writeValue(response.getWriter(), bookings);

        } catch (Exception e) {
            log("Unable to retrieve bookings.", e);

            if (!response.isCommitted()) {
                sendError(response,
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Unable to retrieve bookings.");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        prepareResponse(response);

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("userId") == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Please log in first.");
            return;
        }

        Integer userId = getIntegerAttribute(session, "userId");
        Object roleAttribute = session.getAttribute("userRole");
        String userRole = roleAttribute == null
                ? "" : roleAttribute.toString();

        if (userId == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid user session.");
            return;
        }

        String pathInfo = request.getPathInfo();

        try {
            // POST /api/bookings
            if (pathInfo == null || "/".equals(pathInfo)) {

                if (!"CUSTOMER".equalsIgnoreCase(userRole)) {
                    sendError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Only customers can create bookings.");
                    return;
                }

                createBooking(request, response, userId);
                return;
            }

            String[] parts = pathInfo.split("/");

            // POST /api/bookings/{id}/cancel
            if (parts.length == 3
                    && "cancel".equalsIgnoreCase(parts[2])) {

                if (!"CUSTOMER".equalsIgnoreCase(userRole)) {
                    sendError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Only customers can cancel bookings.");
                    return;
                }

                Integer bookingId = parseId(parts[1]);

                if (bookingId == null) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                            "Invalid booking ID.");
                    return;
                }

                boolean cancelled =
                        bookingDAO.cancelByCustomer(bookingId, userId);

                if (cancelled) {
                    sendSuccess(response, "Booking cancelled successfully.");
                } else {
                    sendError(response, HttpServletResponse.SC_CONFLICT,
                            "Booking could not be cancelled. It may not "
                            + "belong to you or may no longer be pending.");
                }

                return;
            }

            // POST /api/bookings/{id}/status
            if (parts.length == 3
                    && "status".equalsIgnoreCase(parts[2])) {

                if (!"FREELANCER".equalsIgnoreCase(userRole)) {
                    sendError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Only freelancers can update booking status.");
                    return;
                }

                Integer bookingId = parseId(parts[1]);

                if (bookingId == null) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                            "Invalid booking ID.");
                    return;
                }

                StatusRequest statusRequest =
                        mapper.readValue(request.getInputStream(),
                                StatusRequest.class);

                if (statusRequest == null
                        || statusRequest.status == null
                        || statusRequest.status.trim().isEmpty()) {

                    sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                            "Booking status is required.");
                    return;
                }

                String newStatus = statusRequest.status.trim()
                        .toUpperCase(Locale.ROOT);

                if (!"ACCEPTED".equals(newStatus)
                        && !"REJECTED".equals(newStatus)
                        && !"COMPLETED".equals(newStatus)) {

                    sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                            "Status must be ACCEPTED, REJECTED, or COMPLETED.");
                    return;
                }

                Booking booking = bookingDAO.findById(bookingId);

                if (booking == null) {
                    sendError(response, HttpServletResponse.SC_NOT_FOUND,
                            "Booking not found.");
                    return;
                }

                // BookingDAO checks freelancer ownership and valid
                // status transitions.
                boolean updated = bookingDAO.updateStatus(
                        bookingId, userId, newStatus);

                if (!updated) {
                    sendError(response, HttpServletResponse.SC_CONFLICT,
                            "Booking status could not be updated. Check "
                            + "booking ownership and current status.");
                    return;
                }

                // Notify the customer after a successful status update.
                try {
                    String title;
                    String message;

                    switch (newStatus) {
                        case "ACCEPTED":
                            title = "Booking accepted!";
                            message = "Your booking #" + bookingId
                                    + " has been accepted by the freelancer.";
                            break;

                        case "REJECTED":
                            title = "Booking update";
                            message = "Your booking #" + bookingId
                                    + " has been rejected by the freelancer.";
                            break;

                        case "COMPLETED":
                            title = "Booking completed";
                            message = "Your booking #" + bookingId
                                    + " has been marked as completed.";
                            break;

                        default:
                            title = "Booking update";
                            message = "Your booking #" + bookingId
                                    + " status has been updated.";
                    }

                    notificationDAO.create(
                            booking.getCustomerId(),
                            bookingId,
                            title,
                            message,
                            "BOOKING_" + newStatus
                    );

                } catch (Exception notificationError) {
                    log("Booking status updated, but notification could "
                            + "not be saved. Booking ID: " + bookingId,
                            notificationError);
                }

                sendSuccess(response, "Booking updated successfully.");
                return;
            }

            sendError(response, HttpServletResponse.SC_NOT_FOUND,
                    "Invalid booking API endpoint.");

        } catch (DateTimeParseException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid date or time format.");

        } catch (Exception e) {
            log("Booking request failed.", e);

            if (!response.isCommitted()) {
                sendError(response,
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Unable to process the booking request.");
            }
        }
    }

    private void createBooking(HttpServletRequest request,
                               HttpServletResponse response,
                               Integer customerId)
            throws IOException {

        BookingRequest bookingRequest =
                mapper.readValue(request.getInputStream(),
                        BookingRequest.class);

        if (bookingRequest == null
                || bookingRequest.serviceId == null
                || bookingRequest.serviceId <= 0
                || bookingRequest.bookingDate == null
                || bookingRequest.bookingTime == null
                || bookingRequest.address == null
                || bookingRequest.address.trim().isEmpty()) {

            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Service, booking date, booking time, and address "
                    + "are required.");
            return;
        }

        LocalDate bookingDate;
        LocalTime bookingTime;

        try {
            bookingDate = LocalDate.parse(
                    bookingRequest.bookingDate.trim());

            bookingTime = LocalTime.parse(
                    bookingRequest.bookingTime.trim());

        } catch (DateTimeParseException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid date or time. Use YYYY-MM-DD for the date "
                    + "and HH:mm for the time.");
            return;
        }

        if (bookingDate.isBefore(LocalDate.now())) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Booking date cannot be in the past.");
            return;
        }

        ServiceListing service =
                serviceDAO.findById(bookingRequest.serviceId);

        if (service == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND,
                    "Service not found.");
            return;
        }

        if (service.getFreelancerId() == null
                || service.getFreelancerId().equals(customerId)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid freelancer for this booking.");
            return;
        }

        // IMPORTANT: Add a service ACTIVE-status check here if your
        // ServiceListing entity exposes the service status.

        if (service.getPrice() == null
                || service.getPrice().compareTo(java.math.BigDecimal.ZERO) < 0) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "The service has an invalid price.");
            return;
        }

        Booking booking = new Booking();
        booking.setCustomerId(customerId);
        booking.setFreelancerId(service.getFreelancerId());
        booking.setServiceId(service.getServiceId());
        booking.setBookingDate(bookingDate);
        booking.setBookingTime(bookingTime);
        booking.setAddress(bookingRequest.address.trim());
        booking.setMessage(bookingRequest.message);
        booking.setAmount(service.getPrice());
        booking.setStatus("PENDING");

        Booking savedBooking = bookingDAO.save(booking);

        response.setStatus(HttpServletResponse.SC_CREATED);
        mapper.writeValue(response.getWriter(), savedBooking);
    }

    private void prepareResponse(HttpServletResponse response) {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
    }

    private Integer getIntegerAttribute(HttpSession session, String name) {
        Object value = session.getAttribute(name);

        if (value instanceof Number) {
            return ((Number) value).intValue();
        }

        if (value instanceof String) {
            try {
                return Integer.valueOf((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        return null;
    }

    private Integer parseId(String value) {
        try {
            int id = Integer.parseInt(value);
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void sendSuccess(HttpServletResponse response, String message)
            throws IOException {

        mapper.writeValue(response.getWriter(),
                new ApiResponse(true, message));
    }

    private void sendError(HttpServletResponse response,
                           int status,
                           String message) throws IOException {

        response.setStatus(status);
        mapper.writeValue(response.getWriter(),
                new ApiResponse(false, message));
    }

    public static class BookingRequest {
        public Integer serviceId;
        public String bookingDate;
        public String bookingTime;
        public String address;
        public String message;
    }

    public static class StatusRequest {
        public String status;
    }

    public static class ApiResponse {
        public boolean success;
        public String message;

        public ApiResponse() {
        }

        public ApiResponse(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }
}
