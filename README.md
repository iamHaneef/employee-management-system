# 👥 Employee Management System

A console application to manage employees, built with **Core Java 17, Maven, JDBC and PostgreSQL** (no Spring Boot, no Hibernate), with a **Docker image** and a **Jenkins pipeline**.

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-build-C71A36?logo=apachemaven&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-JDBC-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-image-2496ED?logo=docker&logoColor=white)
![Jenkins](https://img.shields.io/badge/Jenkins-pipeline-D24939?logo=jenkins&logoColor=white)

## Features

Add, view, find, update and delete employees, with input validation, a unique email check and clear error messages.

## Architecture

```
Main (console menu) -> Service (rules, validation) -> DAO (JDBC, SQL) -> PostgreSQL
                          |-> Mapper (DTO <-> Entity)
```

| Package | Role |
|---|---|
| `entity`, `dto` | `Employee`, `EmployeeRequestDTO`, `EmployeeResponseDTO` |
| `dao` | SQL with `PreparedStatement` and try-with-resources |
| `service` | Validation and business logic |
| `exception` | `EmployeeNotFoundException`, `InvalidEmployeeDataException`, `DatabaseException` |
| `config` | `DBConnection` (reads environment variables) |
| `main` | `Main` console menu |

## Project structure

```
├── pom.xml
├── Dockerfile
├── Jenkinsfile
├── docs/LEARNING_GUIDE.md
└── src
    ├── main/java/com/example/ems/   (config, dao, dto, entity, exception, main, mapper, service)
    ├── main/resources/              (create-database.sql, schema.sql, sample-data.sql)
    └── test/java/com/example/ems/   (service/EmployeeServiceTest, dao/EmployeeDAOImplIT)
```

## Setup

**1. Database.** In pgAdmin (or psql):

1. On the `postgres` database run `src/main/resources/create-database.sql`.
2. On **`employee_management_db`** run `src/main/resources/schema.sql`.

**2. Environment variables.** The app reads its credentials from the environment, never from code.

| Variable | Required | Default |
|---|---|---|
| `DB_USER` | yes | none |
| `DB_PASSWORD` | yes | none |
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/employee_management_db` |

```powershell
$env:DB_USER = "postgres"
$env:DB_PASSWORD = "your_password"
```

In Eclipse: *Run Configurations → Java Application → Main → Environment* tab → add both variables.

**3. Build and run.**

```
mvn clean package
java -jar target/ems.jar
```

## Tests

| Command | Runs |
|---|---|
| `mvn test` | 23 unit tests (no database needed) |
| `mvn verify -Pintegration-test` | Also the 10 integration tests against PostgreSQL (needs the variables above) |

## Docker

```
docker build -t employee-management-system:latest .

docker run --rm -it -e DB_URL=jdbc:postgresql://host.docker.internal:5432/employee_management_db -e DB_USER=postgres -e DB_PASSWORD=your_password employee-management-system:latest
```

Inside a container, `localhost` is the container itself, so `host.docker.internal` is used to reach PostgreSQL on your PC. The image runs as a non-root user and exposes no ports.

**Local registry** (port 5000):

```
docker run -d -p 5000:5000 -v ems-registry-data:/var/lib/registry --restart unless-stopped --name ems-registry registry:2
docker tag employee-management-system:latest localhost:5000/employee-management-system:latest
docker push localhost:5000/employee-management-system:latest
```

## Jenkins pipeline

`Jenkinsfile` stages: **Checkout → Maven Clean → Compile → Unit Tests → Package → Build Container Image → Start Local Registry → Tag and Push → Show Image and Registry Content → Run Container From Registry**

Setup:

1. Jenkins machine needs Git, JDK 17+, Maven and Docker (running) on its `PATH`. See the manual setup checklist below.
2. Add a credential (*Manage Jenkins → Credentials → Add*): **Username with password**, your PostgreSQL login, ID `ems-db-credentials`. The last stage uses it; it is never stored in the repository.
3. *New Item → Pipeline → Pipeline script from SCM → Git*, repository `https://github.com/iamHaneef/employee-management-system.git`, your branch (for example `*/Haneef`), script path `Jenkinsfile`.
4. **Build Now.**

Each build tags the image with the build number and `latest`. Both names point to the same image.

## Manual setup checklist (not stored in the repository)

These were set up by hand on the development PC. If something stops working or you move to a new machine, start here.

| # | What | Where it lives | How it was set up |
|---|---|---|---|
| 1 | **PostgreSQL server** + `postgres` password | Windows service, port 5432 | Installed with the EDB installer; password chosen during install |
| 2 | **Database and table** | PostgreSQL | pgAdmin: `create-database.sql`, then `schema.sql` on `employee_management_db` |
| 3 | **DB credentials for the app** | Environment variables `DB_USER`, `DB_PASSWORD` | Set per terminal window, and in Eclipse under *Run Configurations → Main → Environment* |
| 4 | **Java 17+ and Maven** | `PATH` | Installed manually; check with `java -version` and `mvn -v` |
| 5 | **Docker Desktop** | Windows app | Must show "Engine running" before any Docker or pipeline step |
| 6 | **Local registry** | Container `ems-registry`, port 5000, volume `ems-registry-data` | Created once with the `docker run -d -p 5000:5000 ...` command in the Docker section. The pipeline also starts it if it is stopped |
| 7 | **Jenkins** | `C:\jenkins\jenkins.war`, data in `C:\Users\<you>\.jenkins` | Started by hand (see below); suggested plugins installed; admin user created |
| 8 | **Jenkins credential** | Jenkins credential store | ID `ems-db-credentials` (username `postgres` and its password) |
| 9 | **Jenkins job** | Jenkins | Pipeline script from SCM, GitHub URL, your branch, script path `Jenkinsfile` |
| 10 | **Container engine choice** | `Jenkinsfile`, `CONTAINER_ENGINE` | Set to `docker` (Podman is not installed) |
| 11 | **Git remote and branch** | Local repo | `origin` points to the GitHub repo; work is on branch `Haneef` |

No password is stored in the repository. Items 1, 3 and 8 hold the secrets.

### Start Jenkins (it stops when its terminal closes)

```
cd C:\jenkins
java -jar jenkins.war --httpPort=8000
```

Wait for "Jenkins is fully up and running", then open `http://localhost:8000`. The port in the browser must match `--httpPort`. Press `Ctrl + C` to stop it. Jobs, credentials and build history are kept in `.jenkins`, so they survive restarts.

### Start-up order after a reboot

1. Start **Docker Desktop** and wait for "Engine running".
2. Check PostgreSQL is running (`services.msc`, service `postgresql-x64-...`).
3. Open a terminal where `mvn -v`, `git --version` and `docker --version` work, and start **Jenkins** from it.
4. Open Jenkins and click **Build Now**.

## Common problems

| Message | Fix |
|---|---|
| `Environment variable DB_USER is not set` | Set the variables in this terminal or the Eclipse run configuration |
| `relation "employees" does not exist` | Run `schema.sql` on `employee_management_db`, not on `postgres` |
| `failed to connect to the docker API` | Start Docker Desktop |
| `'mvn' is not recognized` in Jenkins | Add Maven to the `PATH` and restart Jenkins |

More detail on data flow, exceptions and tests: [`docs/LEARNING_GUIDE.md`](docs/LEARNING_GUIDE.md).