-- Optional: sample data and example queries. Run after schema.sql.
-- employee_id and created_at are filled in by the database.

INSERT INTO employees (name, email, department, salary) VALUES
    ('Asha Raman',   'asha.raman@example.com',   'Engineering', 85000.00),
    ('Ravi Kumar',   'ravi.kumar@example.com',   'Finance',     62000.50),
    ('Meena Iyer',   'meena.iyer@example.com',   'HR',          58000.00);

-- SELECT examples
SELECT * FROM employees ORDER BY employee_id;
SELECT * FROM employees WHERE employee_id = 1;
SELECT * FROM employees WHERE department = 'Engineering';
SELECT department, COUNT(*) AS headcount, AVG(salary) AS avg_salary
FROM employees GROUP BY department;

-- UPDATE example
UPDATE employees SET salary = 90000.00, department = 'Platform' WHERE employee_id = 1;

-- DELETE example
DELETE FROM employees WHERE email = 'meena.iyer@example.com';
