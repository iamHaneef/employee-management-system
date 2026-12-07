# 👥 Employee Management System

A console application to manage employees, built with **Core Java 17, Maven, JDBC and PostgreSQL** (no Spring Boot, no Hibernate), with a **container image (Podman, Docker-compatible)** and an automatically triggered **Jenkins pipeline**.

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-build-C71A36?logo=apachemaven&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-JDBC-4169E1?logo=postgresql&logoColor=white)
![Podman](https://img.shields.io/badge/Podman-container-892CA0?logo=podman&logoColor=white)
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

## Container (Podman)

```
podman build -t employee-management-system:latest .

podman run --rm -it -e DB_URL=jdbc:postgresql://host.containers.internal:5432/employee_management_db -e DB_USER=postgres -e DB_PASSWORD=your_password employee-management-system:latest
```

Inside a container, `localhost` is the container itself, so `host.containers.internal` is used to reach PostgreSQL on your PC. The image runs as a non-root user and exposes no ports.

On Windows, Podman runs containers in a small VM. Run `podman machine start` after every reboot, before using Podman or the pipeline.

**Local registry** (port 5000, plain HTTP, so Podman needs `--tls-verify=false`; always use the full image name `docker.io/library/registry:2`):

```
podman run -d -p 5000:5000 -v ems-registry-data:/var/lib/registry --restart unless-stopped --name ems-registry docker.io/library/registry:2
podman tag employee-management-system:latest localhost:5000/employee-management-system:latest
podman push --tls-verify=false localhost:5000/employee-management-system:latest
```

Docker works the same way: replace `podman` with `docker`, use `host.docker.internal`, and drop `--tls-verify=false`. The `Jenkinsfile` switches engines with `CONTAINER_ENGINE` and `TLS_OPTION`.

## Jenkins pipeline

`Jenkinsfile` stages: **Checkout → Maven Clean → Compile → Unit Tests → Package → Build Container Image → Start Local Registry → Tag and Push → Show Image and Registry Content → Run Container From Registry**

Setup:

1. Jenkins machine needs Git, JDK 17+, Maven and Podman on its `PATH`, and the Podman machine running. Jenkins reads the `PATH` of the terminal it was started from. See the manual setup checklist below.
2. Add a credential (*Manage Jenkins → Credentials → Add*): **Username with password**, your PostgreSQL login, ID `ems-db-credentials`. The last stage uses it; it is never stored in the repository.
3. *New Item → Pipeline → Pipeline script from SCM → Git*, repository `https://github.com/iamHaneef/employee-management-system.git`, your branch (for example `*/Haneef`), script path `Jenkinsfile`.
4. **Build Now** once. This also registers the automatic trigger written in the `Jenkinsfile`.

**Automatic trigger:** the `Jenkinsfile` contains `pollSCM('H/2 * * * *')`, so Jenkins checks GitHub about every 2 minutes and builds when the branch has a new commit (log starts with "Started by an SCM change"). It works only while Jenkins is running; a push made while it is stopped is built after the next start.

Each build tags the image with the build number and `latest`. Both names point to the same image.

## Docker vs Podman: what changes in the Jenkinsfile

The `Dockerfile` and every Maven stage are identical for both engines. Only the `Jenkinsfile` lines below differ. Most stages use `${CONTAINER_ENGINE}`, so switching the engine name changes `build`, `start`, `run`, `tag`, `images`, `rmi`, `pull` and `push` in one place.

| # | Where | Docker | Podman | Why it differs |
|---|---|---|---|---|
| 1 | `environment` | `CONTAINER_ENGINE = 'docker'` | `CONTAINER_ENGINE = 'podman'` | Selects which command every container stage runs |
| 2 | `environment` | *(no such line)* | `TLS_OPTION = '--tls-verify=false'` | Our registry speaks plain HTTP. Docker allows that for `localhost` by default, Podman refuses unless told. For Docker use `TLS_OPTION = ''` (Docker has no such flag on push) |
| 3 | Start Local Registry | `... registry:2` | `... docker.io/library/registry:2` | Podman needs the full image name in a non-interactive run. The full name also works in Docker |
| 4 | Tag and Push | `push ${REGISTRY_IMAGE}:...` | `push ${TLS_OPTION} ${REGISTRY_IMAGE}:...` | Applies the HTTP flag from line 2 |
| 5 | Run Container From Registry | `pull ${REGISTRY_IMAGE}:...` | `pull ${TLS_OPTION} ${REGISTRY_IMAGE}:...` | Same flag for pulling |
| 6 | Run Container From Registry | `host.docker.internal` | `host.containers.internal` | The name a container uses to reach PostgreSQL on the PC |

```diff
 environment {
     IMAGE_NAME       = 'employee-management-system'
-    CONTAINER_ENGINE = 'docker'
+    CONTAINER_ENGINE = 'podman'
+    TLS_OPTION       = '--tls-verify=false'
     REGISTRY_HOST    = 'localhost:5000'
 }

 // Start Local Registry
-... --name ems-registry registry:2
+... --name ems-registry docker.io/library/registry:2

 // Tag and Push to Registry
-runCmd("${CONTAINER_ENGINE} push ${REGISTRY_IMAGE}:${BUILD_NUMBER}")
-runCmd("${CONTAINER_ENGINE} push ${REGISTRY_IMAGE}:latest")
+runCmd("${CONTAINER_ENGINE} push ${TLS_OPTION} ${REGISTRY_IMAGE}:${BUILD_NUMBER}")
+runCmd("${CONTAINER_ENGINE} push ${TLS_OPTION} ${REGISTRY_IMAGE}:latest")

 // Run Container From Registry
-DB_URL = 'jdbc:postgresql://host.docker.internal:5432/employee_management_db'
+DB_URL = 'jdbc:postgresql://host.containers.internal:5432/employee_management_db'
-runCmd("${CONTAINER_ENGINE} pull ${REGISTRY_IMAGE}:${BUILD_NUMBER}")
+runCmd("${CONTAINER_ENGINE} pull ${TLS_OPTION} ${REGISTRY_IMAGE}:${BUILD_NUMBER}")
```

**Unchanged for both:** `Dockerfile`, all Maven stages, `build`, `tag`, `images`, `rmi`, the `curl` registry checks, the credential, and the piped input used in the last stage.

**Outside the Jenkinsfile:**

| | Docker | Podman |
|---|---|---|
| Engine must be running | Docker Desktop shows "Engine running" | `podman machine start` (after every reboot) |
| Tool found by Jenkins | `docker` on the `PATH` of the terminal Jenkins started from | `podman` on that `PATH` |
| Running both at once | Not recommended: both want port 5000 and the Docker API pipe. Run one engine at a time | |

The automatic trigger (`triggers { pollSCM('H/2 * * * *') }`) is not part of this difference. It is the same for both engines.

## Manual setup checklist (not stored in the repository)

These were set up by hand on the development PC. If something stops working or you move to a new machine, start here.

| # | What | Where it lives | How it was set up |
|---|---|---|---|
| 1 | **PostgreSQL server** + `postgres` password | Windows service, port 5432 | Installed with the EDB installer; password chosen during install |
| 2 | **Database and table** | PostgreSQL | pgAdmin: `create-database.sql`, then `schema.sql` on `employee_management_db` |
| 3 | **DB credentials for the app** | Environment variables `DB_USER`, `DB_PASSWORD` | Set per terminal window, and in Eclipse under *Run Configurations → Main → Environment* |
| 4 | **Java 17+ and Maven** | `PATH` | Installed manually; check with `java -version` and `mvn -v` |
| 5 | **Podman** + Podman machine | `C:\Users\<you>\AppData\Local\Programs\Podman` | Installed from podman.io, then `podman machine init` and `podman machine start`. Start the machine after every reboot. Keep Docker Desktop closed (same port 5000) |
| 6 | **Local registry** | Container `ems-registry`, port 5000, volume `ems-registry-data` | Created by the pipeline (or by hand, see Container section) from `docker.io/library/registry:2` |
| 7 | **Jenkins** | `C:\jenkins\jenkins.war`, data in `C:\Users\<you>\.jenkins` | Started by hand (see below); suggested plugins installed; admin user created |
| 8 | **Jenkins credential** | Jenkins credential store | ID `ems-db-credentials` (username `postgres` and its password) |
| 9 | **Jenkins job** | Jenkins | Pipeline script from SCM, GitHub URL, your branch, script path `Jenkinsfile` |
| 10 | **Container engine and TLS flag** | `Jenkinsfile`: `CONTAINER_ENGINE = 'podman'`, `TLS_OPTION = '--tls-verify=false'` | The registry is plain HTTP, so Podman needs the flag. For Docker set the engine to `docker` and `TLS_OPTION` to `''`, and use `host.docker.internal` |
| 11 | **Git remote and branch** | Local repo | `origin` points to the GitHub repo; work is on branch `Haneef` |
| 12 | **Auto trigger** | `Jenkinsfile`, `pollSCM('H/2 * * * *')` | Registered after the first build that runs the file. Do not also tick Poll SCM in the job screen |

No password is stored in the repository. Items 1, 3 and 8 hold the secrets.

### Start Jenkins (it stops when its terminal closes)

```
cd C:\jenkins
java -jar jenkins.war --httpPort=8000
```
### Start Podman (it stops when its terminal closes)

```
podman machine start
```



Start it from a terminal where `podman --version`, `mvn -v` and `git --version` work. Wait for "Jenkins is fully up and running", then open `http://localhost:8000`. The port in the browser must match `--httpPort`. Press `Ctrl + C` to stop it. Jobs, credentials and build history are kept in `.jenkins`, so they survive restarts.

### Start-up order after a reboot

1. Run `podman machine start` (it says "already running" if it is up). Keep Docker Desktop closed.
2. Check PostgreSQL is running (`services.msc`, service `postgresql-x64-...`) check the version too.
3. Open a terminal where `mvn -v`, `git --version` and `podman --version` work, and start **Jenkins** from it.
4. Push a change (the trigger builds it automatically) or click **Build Now**.

---