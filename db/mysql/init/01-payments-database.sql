-- Runs once when the MySQL container is first created.
-- The claims database is created by MYSQL_DATABASE; the payments database gets its own user.
CREATE DATABASE IF NOT EXISTS payments CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'payments'@'%' IDENTIFIED BY 'payments';
GRANT ALL PRIVILEGES ON payments.* TO 'payments'@'%';
FLUSH PRIVILEGES;
