-- Run this ONCE while connected to the default "postgres" database
-- (pgAdmin: Query Tool on "postgres"; DBeaver: SQL editor on "postgres").
-- CREATE DATABASE cannot run inside a transaction block, so run it on its own.
CREATE DATABASE employee_management_db;
