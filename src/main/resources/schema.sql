-- Run this while connected to the employee_management_db database.

CREATE TABLE IF NOT EXISTS employees (
    employee_id INTEGER       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    email       VARCHAR(150)  NOT NULL,
    department  VARCHAR(100)  NOT NULL,
    salary      NUMERIC(12,2) NOT NULL,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_employees_email UNIQUE (email),
    CONSTRAINT ck_employees_salary_positive CHECK (salary > 0)
);
