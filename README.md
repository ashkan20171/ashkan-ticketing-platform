# Ashkan Ticketing Platform

### Modern Customer Support · Ticket Management · Workflow Automation

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-Vite-blue?logo=react)](https://react.dev/)
[![SQLite](https://img.shields.io/badge/Database-SQLite-003B57?logo=sqlite)](https://sqlite.org/)
[![License](https://img.shields.io/badge/License-MIT-lightgrey.svg)](LICENSE)

**Ashkan Ticketing** is a full-stack customer support and service management platform designed to streamline ticket handling, improve team productivity, automate service workflows, and provide actionable operational insights.

The platform combines a modern React interface with a Java 21 and Spring Boot backend, featuring role-based security, SLA monitoring, workflow automation, reporting, and operational visibility.

---

## Overview

Customer support teams need more than a basic ticket inbox. They need reliable workflows, transparent service-level tracking, secure access management, and measurable performance.

Ashkan Ticketing aims to bring these capabilities together in one extensible application.

## Key Features

### Ticket & Customer Support
- Centralized ticket management
- Ticket prioritization and status tracking
- Customer and agent workspaces
- Ticket conversations and activity history
- Knowledge base and notifications

### Security & Identity
- JWT-based authentication
- Role-based access control (RBAC)
- Account lockout and password recovery
- Session management and revocation
- Security event auditing
- Administrative security monitoring

### Workflow Automation
- Configurable ticket assignment rules
- Team-based agent assignment
- Automatic priority overrides
- Workflow execution history
- SLA monitoring and escalation
- Business calendar and holiday support

### Reporting & Analytics
- Ticket and service performance dashboards
- Agent workload and performance insights
- SLA reporting
- Date-range filtering
- CSV, Excel and PDF reporting capabilities
- Scheduled report generation and archive management

### Operational Monitoring
- Email delivery history
- Failed delivery tracking
- Operational event records
- Administrative monitoring endpoints

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, Vite, JavaScript |
| Backend | Java 21, Spring Boot 3 |
| Security | Spring Security, JWT, BCrypt |
| Persistence | Spring Data JPA, SQLite |
| API | RESTful APIs |
| Build | Gradle |
| Testing | Node.js test runner, backend test suite |
| Reporting | CSV, Excel, PDF |
| Email | Spring Mail, SMTP |

---

## Architecture

```text
ashkan-ticketing-platform/
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   └── styles/
│   └── package.json
│
├── backend/
│   └── src/
│       ├── main/
│       │   ├── java/
│       │   └── resources/
│       └── test/
│
├── docs/
├── .env.example
└── README.md
```

*The exact package and component structure may evolve as the platform develops.*

---

## Getting Started

### Prerequisites

- Java 21
- Node.js (LTS)
- npm
- Gradle (or a Gradle Wrapper, if included)

### 1. Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/ashkan-ticketing-platform.git
cd ashkan-ticketing-platform
```

### 2. Configure the backend

Review the environment variables in `.env.example`.

Configure the required application settings, including:

- JWT signing secret
- Database configuration
- SMTP credentials (if email delivery is required)

Never commit production secrets or credentials to source control.

### 3. Start the backend

From the backend directory:

```bash
gradle bootRun
```

### 4. Start the frontend

From the frontend directory:

```bash
npm install
npm run dev
```

Open the local URL printed by Vite.

> Check the project documentation for the exact environment variables, ports, and configuration required by your checkout.

---

## Security Considerations

Security is an important part of the platform design.

- Passwords are handled using BCrypt.
- Refresh tokens are stored as hashes.
- Access to administrative functionality is role-restricted.
- Account lockout helps mitigate repeated failed login attempts.
- Security-related actions are recorded for auditing.
- Production deployments should use HTTPS, secure secret management, and trusted proxy configuration.

Review the deployment configuration before exposing the application publicly.

---

## Quality & Testing

The frontend includes automated Node.js tests.

Backend compilation and integration tests should be executed in an environment with Java 21 and the required Gradle dependencies.

Do not interpret a successful frontend test run as proof that the entire full-stack application has passed production-readiness testing.

---

## Roadmap

- [x] Core ticket management
- [x] Customer and agent workspaces
- [x] Authentication and access control
- [x] SLA monitoring and escalation
- [x] Workflow automation
- [x] Reporting and analytics
- [x] Scheduled reports and email delivery tracking
- [ ] Advanced system health monitoring
- [ ] Production deployment automation
- [ ] Expanded integration and end-to-end testing

---

## Engineering Principles

The project follows these engineering goals:

- Clean and maintainable code
- Separation of concerns
- Secure-by-design development
- Reusable frontend components
- Explicit API contracts
- Data-driven reporting
- Incremental delivery and continuous improvement

---

## Author

**Ashkan**

Software Engineering Project

GitHub: [YOUR_GITHUB_USERNAME](https://github.com/YOUR_GITHUB_USERNAME)

---

## License

This project is distributed under the MIT License. See the `LICENSE` file for details, if included.

---

*Built to demonstrate full-stack engineering, backend security, workflow automation, and practical software architecture.*
