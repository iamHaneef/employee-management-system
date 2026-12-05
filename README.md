# Employee Management System

A console application for managing employees, built with **Core Java 17, Maven, JDBC and PostgreSQL** — no Spring Boot, no Hibernate. It is a learning project: small enough to read in an afternoon, but structured like a real backend (layers, DTOs, custom exceptions, unit + integration tests, container image, CI pipeline).

## 1. Overview

Operations: add, list, find by id, update and delete employees, with input validation and meaningful error handling.
Employee fields: `employeeId` (auto-generated), `name`, `email` (unique), `department`, `salary`, `createdAt`.

## 2. Technologies

| Purpose | Tool |
|---|---|
| Language | Java 17 (compiled with `--release 17`; a newer JDK such as 21 or 25 also works) |
| Build | Maven |
| Database | PostgreSQL + JDBC (`DriverManager`, `Connection`, `PreparedStatement`, `ResultSet`) |
| Tests | JUnit 5 (unit tests with Surefire, integration tests with Failsafe) |
| Container | Podman (the Dockerfile is also Docker-compatible) |
| CI | Jenkins declarative pipeline |

## 3. Architecture

```
Main (console menu)
  -> EmployeeService / EmployeeServiceImpl   business rules, validation, DTO <-> Entity (via EmployeeMapper)
       -> EmployeeDAO / EmployeeDAOImpl      JDBC + SQL only
            -> DBConnection                  opens connections from environment variables
                 -> PostgreSQL
```

| Layer | Responsibility |
|---|---|
| `entity` | `Employee`: one row of the table as an object |
| `dto` | `EmployeeRequestDTO` (input), `EmployeeResponseDTO` (output). The Entity is never exposed |
| `dao` | SQL via `PreparedStatement`, resources closed by try-with-resources, `SQLException` wrapped in `DatabaseException` |
| `service` | Validation, duplicate-email check, not-found handling |
| `exception` | `EmployeeNotFoundException`, `InvalidEmployeeDataException`, `DatabaseException` (all unchecked) |
| `config` | `DBConnection` reads `DB_URL`, `DB_USER`, `DB_PASSWORD` |
| `mapper` | `EmployeeMapper` converts DTO <-> Entity |
| `main` | `Main` console menu; the place where exceptions are caught and shown to the user |

A deeper walkthrough (data flow, exception flow, tests, Maven/Podman/Jenkins) is in [`docs/LEARNING_GUIDE.md`](docs/LEARNING_GUIDE.md).

## 4. Folder structure

```
employee-management-system/
├── pom.xml
├── Dockerfile
├── Jenkinsfile
├── .gitignore
├── README.md
├── docs/
│   └── LEARNING_GUIDE.md
└── src/
    ├── main/
    │   ├── java/com/example/ems/
    │   │   ├── config/DBConnection.java
    │   │   ├── dao/{EmployeeDAO, EmployeeDAOImpl}.java
    │   │   ├── dto/{EmployeeRequestDTO, EmployeeResponseDTO}.java
    │   │   ├── entity/Employee.java
    │   │   ├── exception/{EmployeeNotFoundException, InvalidEmployeeDataException, DatabaseException}.java
    │   │   ├── main/Main.java
    │   │   ├── mapper/EmployeeMapper.java
    │   │   └── service/{EmployeeService, EmployeeServiceImpl}.java
    │   └── resources/
    │       ├── create-database.sql
    │       ├── schema.sql
    │       ├── sample-data.sql
    │       └── application.properties.example
    └── test/java/com/example/ems/
        ├── dao/EmployeeDAOImplIT.java        (integration, needs PostgreSQL)
        └── service/EmployeeServiceTest.java  (unit, no database)
```

## 5. Database setup

1. Install PostgreSQL and remember the password of your user (usually `postgres`).
2. Create the database (run on the default `postgres` database): `src/main/resources/create-database.sql`
   ```sql
   CREATE DATABASE employee_management_db;
   ```
3. Connect to `employee_management_db` and run `src/main/resources/schema.sql` (creates the `employees` table with a primary key, a unique email constraint and a positive-salary check).
4. Optional: run `src/main/resources/sample-data.sql` for sample rows plus `SELECT`, `UPDATE` and `DELETE` examples.

**pgAdmin**: right-click *Servers → Register → Server* (host `localhost`, port `5432`, your user/password) → expand *Databases* → right-click `postgres` → *Query Tool* → paste step 2 → run. Refresh, select `employee_management_db` → *Query Tool* → paste `schema.sql` → run (F5).

**DBeaver**: *New Database Connection → PostgreSQL* (host `localhost`, port `5432`, database `postgres`, user/password; let it download the driver) → open an SQL editor → run step 2 → create a second connection to `employee_management_db` (or change the active database) → run `schema.sql` (Alt+X runs the whole script).

**psql alternative**:
```
psql -U postgres -f src/main/resources/create-database.sql
psql -U postgres -d employee_management_db -f src/main/resources/schema.sql
```

## 6. Environment variables

| Variable | Required | Meaning |
|---|---|---|
| `DB_USER` | yes | PostgreSQL user |
| `DB_PASSWORD` | yes | PostgreSQL password |
| `DB_URL` | no | Default `jdbc:postgresql://localhost:5432/employee_management_db` |

The code never contains a password. `application.properties.example` is only a reminder of the names; the app does not read it.

Set them in the shell you will use:

```
# Windows PowerShell
$env:DB_USER = "postgres"
$env:DB_PASSWORD = "your_password"

# Windows cmd
set DB_USER=postgres
set DB_PASSWORD=your_password

# Linux / macOS
export DB_USER=postgres
export DB_PASSWORD=your_password
```

These last only for that terminal window. Do not commit real values to Git.

## 7. Eclipse import

1. *File → Import → Maven → Existing Maven Projects* → select the project folder → *Finish*.
2. Wait for Maven to download dependencies (bottom-right progress bar).
3. Check the JRE: *Project → Properties → Java Compiler* should show 17 (Maven sets it from `pom.xml`). If you have a newer JDK, that is fine.
4. If you see errors after the first import: right-click the project → *Maven → Update Project…* → tick *Force Update of Snapshots/Releases*.
5. To run `Main` from Eclipse: right-click `Main.java` → *Run As → Run Configurations… → Java Application* → *Environment* tab → add `DB_USER` and `DB_PASSWORD` → *Run*. Type the menu choices in the *Console* view.

## 8. Run the application

From a terminal in the project folder (with the environment variables set):

```
mvn clean package
java -jar target/ems.jar
```

Choose 1–6 from the menu. Option 6 exits.

## 9. Tests

| Command | What it does |
|---|---|
| `mvn clean` | Deletes `target/` |
| `mvn compile` | Compiles `src/main/java` |
| `mvn test` | Compiles and runs **unit tests** (`*Test`) — no database needed |
| `mvn package` | Runs unit tests, then builds `target/ems.jar` (runnable jar with the PostgreSQL driver inside) |
| `mvn verify` | Same as package; integration tests are **not** run |
| `mvn verify -Pintegration-test` | Also runs `*IT` tests against PostgreSQL (needs the env vars and the table) |

Integration tests create rows with random emails and delete only what they created, but running them against a separate test database is a good habit.

Reports: `target/surefire-reports/` (unit) and `target/failsafe-reports/` (integration).

## 10. Podman image

Build the jar first (the Dockerfile copies `target/ems.jar`), then:

```
mvn clean package
podman build -t employee-management-system:latest .
podman run --rm -it \
  -e DB_URL=jdbc:postgresql://host.containers.internal:5432/employee_management_db \
  -e DB_USER=postgres \
  -e DB_PASSWORD=your_password \
  employee-management-system:latest
```

(PowerShell: use a backtick `` ` `` instead of `\` for line breaks, or put it on one line.)

**How the container reaches PostgreSQL on your machine.** Inside a container, `localhost` means the container itself, not your computer. Podman provides the special name `host.containers.internal` that points to the host (Docker uses `host.docker.internal`). So the JDBC URL uses that name instead of `localhost`. Also check that PostgreSQL accepts the connection: `listen_addresses` in `postgresql.conf` must allow it (not only `localhost`) and `pg_hba.conf` needs a rule for the connecting address. On Linux, `--network=host` is an alternative that lets `localhost` work.

`-it` is required because the app reads the menu choices from your keyboard.

## 11. Jenkins pipeline

**Prerequisites on the Jenkins machine/agent**: Git, a JDK (17 or newer), Maven and Podman (or Docker) available on the `PATH` of the user that runs Jenkins. Plugins: *Git* and *Pipeline* (and *JUnit* for the test report) — all are in Jenkins' suggested plugins.

**Set up**
1. Push this project to a GitHub repository (see below).
2. In Jenkins: *New Item → Pipeline*.
3. *Pipeline → Definition: Pipeline script from SCM → SCM: Git*, enter the repository URL (for a private repo add *Credentials*), branch `*/main`, *Script Path*: `Jenkinsfile`.
4. *Save → Build Now*.

**Stages**: Checkout → Maven Clean → Compile → Unit Tests (JUnit report published, reports archived) → Package (`ems.jar` archived) → Build Container Image (`podman build`, local only, nothing is pushed). A compile error or failing test stops the pipeline.

The `Jenkinsfile` uses `sh` on Linux and `bat` on Windows, and the `CONTAINER_ENGINE` variable at its top selects `podman` or `docker`. Integration tests are intentionally not part of the pipeline because they need a database.

**Push to GitHub**
```
git init
git add .
git commit -m "Initial commit: Employee Management System"
git branch -M main
git remote add origin https://github.com/<your-user>/employee-management-system.git
git push -u origin main
```
