CREATE DATABASE IF NOT EXISTS async_banking
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'async_user'@'localhost' IDENTIFIED BY '12345678';

GRANT ALL PRIVILEGES ON async_banking.* TO 'async_user'@'localhost';

FLUSH PRIVILEGES;
