# Warehouse Management System (WMS)

Hi! This is my first project back on GitHub. After graduating with a Computer Science degree from Nottingham Trent University, I spent a couple of years working in warehouse operations. Now, I'm diving back into software development, refreshing my Java skills, and building things from scratch instead of just following tutorials. 

Since I've spent plenty of time working in actual warehouses, building a WMS felt like a fun, practical way to tie my real-world experience together with backend programming.

## What it does

This is a Java backend application designed to handle core warehouse and inventory tasks:
- **Product & Supplier Tracking**: Managing items, suppliers, and details.
- **Inventory Management**: Using an `InventoryPlanner` logic layer to handle stock additions, reductions, bin capacities, and overflow across multiple locations.
- **Transaction History**: Logging inbound, outbound, and movement transactions.
- **Database Persistence**: Connecting to PostgreSQL using pure JDBC and a custom DAO (Data Access Object) pattern.

## Tech Stack

- **Language**: Java 
- **Database**: PostgreSQL (via Spring JDBC)
- **Testing**: JUnit 5 (with isolated database sandboxing so tests never touch production data)
- **IDE**: IntelliJ IDEA

## 📁 Project Structure

```text
```text
WarehouseProject/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── practice/                 # Sandbox / practice files
│   │   │   │
│   │   │   └── warehouse/
│   │   │       ├── controllers/          # REST API controllers
│   │   │       ├── dao/                  # Database access (JDBC / JdbcTemplate)
│   │   │       ├── dto/                  # API request and response DTOs
│   │   │       ├── exceptions/           # Custom exceptions and global exception handling
│   │   │       ├── managers/             # Services and legacy business logic managers
│   │   │       ├── model/                # Domain entities
│   │   │       ├── Main.java             # Console application entry point
│   │   │       ├── WarehouseApplication.java  # Spring Boot entry point
│   │   │       └── Utility.java          # Helper utilities
│   │   │
│   │   └── resources/
│   │       ├── application.properties       # Main application configuration
│   │       └── application-test.properties  # Test database configuration
│   │
│   └── test/
│       └── java/                       # Integration and automated tests
│
├── pom.xml                             # Maven dependencies and build configuration
└── README.md
```
