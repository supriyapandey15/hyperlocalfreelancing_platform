# SkillSphere – Hyperlocal Freelancing Platform

**Connecting Local Talent with Local Opportunities**

SkillSphere is a web-based hyperlocal freelancing platform designed to connect customers with skilled freelancers in their nearby areas. The platform aims to make it easier for customers to access local services and for freelancers to showcase their skills and find opportunities.

The project is currently under active development. Core authentication, dashboard, and database-related modules have been developed, while additional platform functionalities are planned.

---

## Project Overview

SkillSphere aims to provide a common platform where:

- Customers can access a dashboard.
- Administrators can securely access the admin dashboard.
- Application data can be stored and retrieved through a MySQL database.
- Future modules can support local freelancer discovery and service management.

## Current Development Status

**Status: Core Modules Developed – Additional Features in Progress**

### Completed Modules

| Module | Status |
|---|---|
| Maven project setup and configuration | Completed |
| Frontend project structure | Completed |
| MySQL database connectivity | Completed |
| Hibernate integration | Completed |
| Database data fetching | Completed |
| Admin login authentication | Completed |
| Admin passkey authentication | Completed |
| Admin dashboard | Completed |
| Customer dashboard | Completed |

### Development Highlights

- Implemented admin authentication.
- Integrated passkey-based authentication for the admin login flow.
- Developed the admin dashboard.
- Developed the customer dashboard.
- Established database connectivity with MySQL.
- Integrated Hibernate for database operations.
- Implemented data fetching from the database.

*The completion statuses above describe the modules developed so far. Individual features should be considered complete only after their functionality has been tested.*

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Backend development |
| JSP / Servlets | Web application and request handling |
| HTML | Web page structure |
| CSS | Styling and layout |
| JavaScript | Frontend interactions |
| MySQL | Database management |
| Hibernate ORM | Database interaction |
| Maven | Dependency and project management |
| Apache Tomcat 11 | Application server |
| WebAuthn / Passkeys | Admin passwordless authentication |
| Git and GitHub | Version control and project hosting |

---

## Application Architecture

The application follows a Java-based web architecture:

1. **Frontend:** HTML, CSS, JavaScript, and JSP.
2. **Backend:** Java Servlets handle application requests and business logic.
3. **Database Layer:** Hibernate manages database operations.
4. **Database:** MySQL stores application information.
5. **Authentication:** Admin login and passkey authentication.

---

## Project Structure

```text
Hyperlocalfreelancing/
│
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── skillsphere/
│       │           ├── servlet/
│       │           ├── dao/
│       │           ├── model/
│       │           └── util/
│       │
│       ├── resources/
│       │
│       └── webapp/
│           ├── WEB-INF/
│           ├── admin-dashboard.html
│           ├── admin-passkey-login.html
│           └── customer-dashboard.html
│
├── pom.xml
├── README.md
└── .gitignore
```

*This is an indicative structure. Update it if your actual package or file names differ.*

---

## Future Improvements

The following features are planned to make SkillSphere a more complete hyperlocal freelancing platform.

### 1. Freelancer Management
- Freelancer registration and login.
- Freelancer profile creation and editing.
- Skills and service listing.
- Portfolio management.

### 2. Location-Based Services
- Search for freelancers in nearby locations.
- Location-based service recommendations.
- Filtering by skills and service categories.

### 3. Service Booking
- Customers can request services.
- Freelancers can accept or reject requests.
- Booking status tracking.
- Booking history.

### 4. Payment Integration
- Secure online payment gateway.
- Payment status tracking.
- Transaction history.

### 5. Reviews and Ratings
- Customer feedback.
- Freelancer ratings.
- Review management.

### 6. Notifications
- Booking notifications.
- Service request updates.
- Account-related notifications.

### 7. Admin Enhancements
- Improved admin analytics.
- User and freelancer management.
- Service and booking monitoring.
- Reports and activity tracking.

### 8. Testing and Deployment
- Functional testing.
- Integration testing.
- Security testing.
- Responsive design improvements.
- Production deployment.

---

## Installation and Setup

### Prerequisites

Install the following before running the application:

- Java Development Kit (JDK)
- Apache Maven
- MySQL Server
- Apache Tomcat 11
- Eclipse IDE or another Java IDE

### Steps to Run the Project

**1. Clone the repository**

```bash
git clone https://github.com/supriyapandey15/hyperlocalfreelancing_platform.git
```

**2. Open the project**

Import the project into Eclipse as an existing Maven project.

**3. Configure the database**

Create the required MySQL database and configure the database connection details in your application's configuration.

**4. Configure dependencies**

Run:

```bash
mvn clean install
```

**5. Configure Tomcat**

Add the project to Apache Tomcat 11 using your IDE.

**6. Run the application**

Start the Tomcat server and open the application in your browser:

```text
http://localhost:8080/hyperlocalfreelancing/
```

*The database name, configuration file, and application URL may need adjustment according to your local setup.*

---

## Security Considerations

- Admin authentication is implemented.
- Passkey-based admin authentication is integrated.
- Database credentials should not be committed to a public repository.
- Sensitive configuration values should be managed securely.
- Authentication and session handling should be tested before production deployment.

---

## Project Goals

The long-term goal of SkillSphere is to build a reliable hyperlocal freelancing ecosystem that:

- Connects customers with nearby skilled professionals.
- Provides freelancers with opportunities to showcase their skills.
- Simplifies local service discovery and booking.
- Provides administrators with tools to manage the platform.

---

## Repository

GitHub: https://github.com/supriyapandey15/hyperlocalfreelancing_platform

---

## Author

**Supriya Pandey**

Project: SkillSphere – Hyperlocal Freelancing Platform

---

*This project is being developed as a practical web application to strengthen skills in Java development, database integration, web technologies, authentication, and software project development.*
