# Learning Guide

## 1. Execution flow

1. `Main.main` builds the objects by hand: `new EmployeeServiceImpl(new EmployeeDAOImpl())`.
2. It prints the menu and reads a choice with `Scanner`.
3. The choice calls a method such as `addEmployee`, which reads the fields from the keyboard and builds an `EmployeeRequestDTO`.
4. The service validates, converts, checks for duplicates and calls the DAO.
5. The DAO gets a connection from `DBConnection`, runs a `PreparedStatement`, closes everything and returns an Entity.
6. The service converts the Entity to an `EmployeeResponseDTO`; `Main` prints it.
7. Any exception thrown on the way is caught in `Main.handleChoice`, a message is printed, and the menu appears again.

## 2. How data moves (Add Employee)

```
keyboard text
  -> EmployeeRequestDTO        (Main)
  -> validate                  (Service: rules)
  -> Employee entity           (EmployeeMapper.toEntity: trim, lower-case email)
  -> INSERT ... RETURNING      (DAO: PreparedStatement parameters ?)
  -> PostgreSQL row            (database generates employee_id and created_at)
  -> Employee entity with id   (DAO reads RETURNING values)
  -> EmployeeResponseDTO       (EmployeeMapper.toResponseDTO)
  -> printed on the console    (Main)
```

Reading goes the other way: `ResultSet` row → `Employee` (DAO `mapRow`) → `EmployeeResponseDTO` (mapper) → console.

Why DTOs? The caller's input (no id, no createdAt) and the output (everything) are different shapes, and the database model can change without changing what callers see.

## 3. How exceptions travel

| Where it starts | Exception | What happens |
|---|---|---|
| Service validation fails, or the email is taken | `InvalidEmployeeDataException` | Thrown in the service, travels up to `Main`, printed as `Error: ...` |
| Service finds no employee for an id (or DAO `update`/`delete` returns `false`) | `EmployeeNotFoundException` | Same path |
| `SQLException` in the DAO, or a missing `DB_USER`/`DB_PASSWORD` | `DatabaseException` | The DAO wraps the `SQLException` as the *cause*, nothing is swallowed. `Main` prints the message and the cause's message |

All three are unchecked (`RuntimeException`), so intermediate layers do not need `throws` clauses; each layer either handles the exception or lets it pass. Only `Main`, the outermost layer, turns exceptions into user-facing text.

The DAO does not decide business meaning: `update` returns `false` for "no such row", and the **service** decides that this is an `EmployeeNotFoundException`.

Known limitation to think about: the duplicate-email check in the service and the `INSERT` are two separate steps. If two users add the same email at the same instant, the database `UNIQUE` constraint still rejects the second one, and it surfaces as a `DatabaseException`.

## 4. How the JUnit tests validate the application

**Unit tests (`EmployeeServiceTest`)** test the business rules with a hand-written `FakeEmployeeDAO` (a `Map` in memory). They run in milliseconds, need no database, and cover: successful creation, normalisation, blank name, bad email format, bad salary, duplicate email, not-found on get/update/delete, update keeps `createdAt`. Because the service receives its DAO through the constructor, swapping the real DAO for the fake needs no special tool.

**Integration tests (`EmployeeDAOImplIT`)** run the real `EmployeeDAOImpl` against real PostgreSQL: insert, select by id / email / all, update, delete, missing rows, and the database `UNIQUE` constraint. They check that the SQL and the column mapping are right, which a fake can never prove.

Naming decides who runs them: Surefire runs `*Test` during `mvn test`; Failsafe runs `*IT` during `mvn verify -Pintegration-test`.

**JUnit 5 annotations used**

| Annotation | Meaning |
|---|---|
| `@Test` | Marks a test method |
| `@BeforeEach` / `@AfterEach` | Run before / after every test (fresh fake in unit tests, cleanup in integration tests) |
| `@DisplayName` | Readable name in reports |
| `@ParameterizedTest` + `@ValueSource` | Run the same test with several inputs (bad emails, bad salaries) |

**Assertions used**: `assertEquals`, `assertNotNull`, `assertTrue`, `assertFalse`, and `assertThrows(SomeException.class, () -> ...)`, which passes only if that exception is thrown and also returns it so you can check its message.

## 5. How Maven, Podman and Jenkins work together

- **Maven** turns source into results through lifecycle phases: `clean` → `compile` → `test` → `package` → `verify`. `pom.xml` says which Java version, which libraries and which plugins take part: the compiler plugin compiles, Surefire runs unit tests, Shade builds the runnable `ems.jar`, Failsafe runs integration tests when the profile is on.
- **Podman** packages the finished `ems.jar` with a Java runtime into an image. Configuration (database credentials) stays outside the image and is passed with `-e` when the container starts.
- **Jenkins** is the robot that repeats those steps the same way on every build: fetch code from GitHub, run `mvn clean`, `compile`, `test`, `package`, then `podman build`. If compilation or a test fails, the pipeline stops, so a broken change never becomes an image.

```
git push -> GitHub -> Jenkins -> mvn clean/compile/test/package -> ems.jar -> podman build -> image
```
