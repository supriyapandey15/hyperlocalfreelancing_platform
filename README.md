# SkillSphere – Hyperlocal Freelancing Platform

SkillSphere is a web-based hyperlocal freelancing platform designed to connect customers with local freelancers and service providers. It aims to make it easier for users to discover local services, communicate with service providers, and access freelance opportunities.

## Project Overview

The platform focuses on building a connection between customers and freelancers within their local area. It provides a centralized platform for discovering and managing local service opportunities.

## Features

- User registration and login
- Admin authentication
- Admin passkey authentication using WebAuthn
- Password hashing using BCrypt
- Local freelancer and service-provider platform
- Database integration using Hibernate
- Secure session management
- Responsive web interface

*Note: Include only features that are implemented and tested in your current project.*

## Technologies Used

| Technology | Purpose |
|---|---|
| Java | Backend development |
| Java Servlets | Request handling |
| HTML | Page structure |
| CSS | Styling |
| JavaScript | Client-side functionality |
| Hibernate | ORM and database operations |
| MySQL | Database |
| Maven | Dependency management |
| Apache Tomcat 11 | Application server |
| Selenium | UI automation testing (if implemented) |

## Security

- BCrypt password hashing
- WebAuthn-based passkey authentication
- Server-side credential verification
- Session management
- Protected admin authentication flow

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
│       └── webapp/
│           ├── WEB-INF/
│           ├── css/
│           ├── js/
│           └── *.html
│
├── pom.xml
├── README.md
└── .gitignore
```

## Prerequisites

Before running the project, install:

- JDK 17 or compatible Java version
- Apache Maven
- Apache Tomcat 11
- MySQL Server
- Eclipse IDE or another Java IDE

## Installation and Setup

### 1. Clone the repository

```bash
git clone https://github.com/YOUR-USERNAME/Hyperlocalfreelancing.git
```

### 2. Open the project

Import the project into Eclipse as an existing Maven project.

### 3. Configure the database

- Start MySQL Server.
- Create the project database.
- Configure the database connection in the project's configuration file.
- Execute the required SQL table creation scripts.

### 4. Build the project

Open a terminal in the project directory and run:

```bash
mvn clean package
```

### 5. Run the application

- Configure Apache Tomcat 11 in Eclipse.
- Add the project to the Tomcat server.
- Start the server.
- Open the application in your browser:

```text
http://localhost:8080/hyperlocalfreelancing/
```

## Testing

Testing can include:

- User registration validation
- Login and authentication
- Admin authentication
- Passkey registration and verification
- Session handling
- Database operations

## Future Enhancements

- Freelancer profile management
- Service search and filtering
- Location-based service discovery
- Booking and appointment management
- Reviews and ratings
- Payment integration
- Notifications and messaging

## Author

**Supriya Pandey**

Java | Web Development | Software Testing

## License

This project is developed for learning and portfolio purposes.
