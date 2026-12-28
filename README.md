# Warehouse Management System (WMS)

Hi! This is my first project back on GitHub. After graduating with a Computer Science degree from Nottingham Trent University, I spent a couple of years working in warehouse operations. Now, I'm diving back into software development, refreshing my Java skills, and building things from scratch instead of just following tutorials.

Since I've spent plenty of time working in actual warehouses, building a WMS felt like a fun, practical way to tie my real-world experience together with backend programming.

## What it does

A Java-based Warehouse Management System providing both a REST API and a console application to manage core warehouse operations.

- **Product & Supplier Management**: Create, update, retrieve, and delete products and supplier records.
- **Employee Management**: Manage employee records with role-based access.
- **Inventory Management**: Receive, dispatch, and transfer stock between warehouse locations, with validation for stock availability and storage capacity.
- **Inventory Planning**: Uses an `InventoryPlanner` logic layer to handle stock allocation, reductions, bin capacities, and overflow across multiple locations.
- **Transaction History**: Automatically records inbound, outbound, and stock transfer operations, maintaining an audit trail.
- **Authentication & Authorisation**: Spring Security with JWT-based authentication, BCrypt password hashing, and role-based endpoint permissions.
- **API Documentation**: Interactive API documentation through Swagger UI and OpenAPI.
- **Exception Handling & Logging**: Centralised exception handling, request validation, and structured application logging.

## Tech Stack

- **Language**: Java 17
- **Framework**: Spring Boot
- **Security**: Spring Security, JWT, BCrypt
- **Database**: PostgreSQL
- **Database Access**: Spring JDBC (`JdbcTemplate`), DAO pattern
- **API**: REST, Spring MVC
- **Documentation**: Springdoc OpenAPI, Swagger UI
- **Testing**: JUnit 5, Spring Boot Test, MockMvc
- **Build Tool**: Maven
- **IDE**: IntelliJ IDEA

## Architecture

The application follows a layered architecture with clear separation of responsibilities:

- **Controllers**: Handle HTTP requests and responses.
- **Services**: Contain business logic and coordinate application operations.
- **DAOs**: Handle database operations using Spring JDBC.
- **DTOs**: Separate API request and response structures from domain entities.
- **Exception Handling**: Centralised handling of application exceptions and consistent API error responses.

Constructor-based dependency injection is used to manage application components through Spring.

## Testing

The project includes automated integration tests using JUnit 5, Spring Boot Test, and MockMvc.

Tests cover:
- REST API endpoints and HTTP response codes.
- Request validation and exception handling.
- Database persistence and business rules.
- JWT authentication and role-based authorisation.
- Inventory operations and transaction history.

A separate test database is configured through Spring profiles to keep automated tests isolated from the main application database.

## API Documentation

Interactive API documentation is available through Swagger UI when the application is running:

- **Swagger UI**: `/swagger-ui.html`
- **OpenAPI specification**: `/v3/api-docs`

Protected endpoints support JWT Bearer token authentication through the Swagger interface.

## Project Structure

```text
WarehouseProject/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── practice/                  # Sandbox / practice files
│   │   │   │
│   │   │   └── warehouse/
│   │   │       ├── config/                 # Application and OpenAPI configuration
│   │   │       ├── security/               # Spring Security, JWT and authentication
│   │   │       ├── controllers/            # REST API controllers
│   │   │       ├── dao/                    # Database access (JdbcTemplate)
│   │   │       ├── dto/                    # API request and response DTOs
│   │   │       ├── exceptions/             # Custom exceptions and global handling
│   │   │       ├── services/               # Application and business logic
│   │   │       ├── model/                  # Domain entities
│   │   │       ├── Main.java               # Console application entry point
│   │   │       ├── WarehouseApplication.java
│   │   │       └── Utility.java            # Helper utilities
│   │   │
│   │   └── resources/
│   │       ├── application.properties      # Main application configuration
│   │       └── application-test.properties # Test database configuration
│   │
│   └── test/
│       └── java/                           # Integration and automated tests
│
├── pom.xml                                 # Maven dependencies and configuration
└── README.md
```

## Security

- Stateless authentication using Spring Security and JWT.
- BCrypt password hashing.
- Role-based authorisation for `ADMIN`, `MANAGER`, and `EMPLOYEE`.
- Protected REST endpoints require JWT Bearer authentication.

## Configuration

Uses Spring Boot configuration files and environment variables for database credentials and JWT signing secrets.

| Environment Variable | Purpose |
| --- | --- |
| `DB_URL` | Main database URL |
| `TEST_DB_URL` | Test database URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Base64-encoded JWT signing secret |

## Running the Project

Prerequisites: Java 17, Maven, and PostgreSQL.

1. Clone the repository.
2. Create the required PostgreSQL databases.
3. Configure the environment variables listed above.
4. Start the application:
   ```bash
   mvn spring-boot:run
   ```

Run tests:
```bash
mvn clean test
```

Swagger UI: `http://localhost:8080/swagger-ui.html`