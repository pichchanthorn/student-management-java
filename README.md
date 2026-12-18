# Student Management

A simple **console Student Management application** written in Java. It stores students in a PostgreSQL database using JDBC.

This project is for the course **OOP Using Java**, Year 3 Semester 2, at **BBU**.

## Features

- **Add** a new student (name and age)
- **List** all students
- **Detail** - show one student by ID
- Delete Student and Update Student appear in the menu but are **not implemented yet**

## Tech Stack

- Java (JDK)
- JDBC (PostgreSQL JDBC driver)
- PostgreSQL 17
- Docker Compose (to run PostgreSQL)
- IntelliJ IDEA

## Architecture

The project follows the **MVC-style layered architecture**. Each layer only talks to the layer next to it:

```
View  ->  Controller  ->  Service  ->  Repository  ->  Database
                                           |
                  Model (Student) is passed between all layers
```

| Package      | Responsibility                                                                 |
|--------------|--------------------------------------------------------------------------------|
| `controller` | Receives requests from the view and calls the service.                         |
| `db`         | Opens the JDBC connection to PostgreSQL (`DbConnection`, `TestConnection`).    |
| `model`      | The `Student` class (id, name, age).                                           |
| `repository` | Talks to the database with SQL (`StudentRepository` interface + `StudentRepositoryImpl`). |
| `service`    | Business logic between the controller and the repository.                      |
| `view`       | Console menu and user input/output (`StudentView`).                            |

## Project Structure

```
StudentManagement/
├── deployments/
│   └── postgres/
│       └── docker-compose.yml      # PostgreSQL 17 container
├── extras/
│   ├── StudentSwingView.java       # optional Swing GUI (not compiled by default)
│   └── StudentWebView.java         # optional web page on http://localhost:8081
├── sql/
│   └── schema.sql                  # creates the student table
├── src/
│   ├── controller/
│   │   └── StudentController.java
│   ├── db/
│   │   ├── DbConnection.java
│   │   └── TestConnection.java
│   ├── model/
│   │   └── Student.java
│   ├── repository/
│   │   ├── StudentRepository.java
│   │   └── StudentRepositoryImpl.java
│   ├── service/
│   │   ├── StudentService.java
│   │   └── StudentServiceImpl.java
│   ├── view/
│   │   └── StudentView.java
│   └── StudentApplication.java     # main class
├── .gitignore
├── README.md
└── StudentManagement.iml
```

## Prerequisites

- **JDK** (a recent version, for example JDK 17 or newer)
- **Docker Desktop** (to run PostgreSQL with Docker Compose)
- **PostgreSQL JDBC driver** `postgresql-42.7.4.jar` (download from <https://jdbc.postgresql.org/download/>)
- **IntelliJ IDEA** (recommended)

## How to Run

1. **Start PostgreSQL** with Docker Compose:

   ```bash
   cd deployments/postgres
   docker compose up -d
   ```

2. **Create the `student` table** using `sql/schema.sql`. For example, from the project root:

   ```bash
   docker exec -i postgres17 psql -U postgres -d postgres < sql/schema.sql
   ```

   You can also paste the contents of `sql/schema.sql` into any PostgreSQL client (DBeaver, pgAdmin, IntelliJ Database tool).

3. **Add the JDBC jar as a library** in IntelliJ IDEA:
   `File > Project Structure > Libraries > + > Java`, then choose `postgresql-42.7.4.jar` and apply it to the `StudentManagement` module.

4. **Run** `StudentApplication` (`src/StudentApplication.java`) and use the menu in the Run console.

## Database Settings

These values are set in `src/db/DbConnection.java` and `deployments/postgres/docker-compose.yml`:

| Setting  | Value       |
|----------|-------------|
| Host     | `localhost` |
| Port     | `54103` (mapped to 5432 inside the container) |
| Database | `postgres`  |
| User     | `postgres`  |

> **Note:** The database password is written directly in the code and in `docker-compose.yml`. It is for **local development only**. Never use it, or hard-code passwords like this, in a real or production system.

## Sample Console Output

```
================
1. Add Student
2. List Student
3. Delete Student
4. Update Student
5. Detail Student
6. Exit
================
Select option: 2
2. List Student
---------------------------
========================
ID: 1
Name: Sok
Age: 20
========================
---------------------------
```

## Optional: Swing GUI

`extras/StudentSwingView.java` is an **optional Swing GUI**. It is **not part of the lecturer's lesson** and is **not compiled by default** because it lives outside `src/`. To try it, move it back into `src/view/` yourself.

## Optional: Web Interface

`extras/StudentWebView.java` is a small **optional web page** for adding and listing students in the browser. It uses only the JDK (`com.sun.net.httpserver`) and calls `StudentController`, like the console view. It is **not part of the lecturer's lesson**.

1. Make sure **Docker PostgreSQL is running** (`docker compose up -d`) and the `student` table exists.
2. In IntelliJ IDEA, right-click the `extras` folder > **Mark Directory as** > **Sources Root**.
3. Run `StudentWebView` (it has its own `main` method).
4. Open <http://localhost:8081> in your browser.

> Marking `extras` as a Sources Root also makes IntelliJ compile `StudentSwingView.java` (it compiles fine). IntelliJ may show a "package name does not correspond to the file path" warning for it. That is harmless.

## Known Issue

The menu shows `6. Exit`, but the loop in `StudentView.run()` only stops when the option is `3` (`while (option != 3)`). Choosing `6` only prints `3. Invalid option` and the menu appears again, while choosing `3` (which is "Delete Student" in the menu) prints the same message and then exits the program. This is the same behavior as the lecturer's code and was intentionally left unchanged.
