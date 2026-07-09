-- SQL Script for creating and initializing helpdesk_cloud database
-- Compatible with local and cloud MySQL database servers (e.g. AWS RDS, GCP Cloud SQL, Azure MySQL)

-- 1. Create Database if not exists
CREATE DATABASE IF NOT EXISTS helpdesk_cloud;
USE helpdesk_cloud;

-- 2. Create Users Table
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(120) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Create Tickets Table
CREATE TABLE IF NOT EXISTS tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_number VARCHAR(50) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    category VARCHAR(50) NOT NULL,
    description LONGTEXT NOT NULL,
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    assigned_team VARCHAR(100) DEFAULT NULL,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Create Knowledge Base Table
CREATE TABLE IF NOT EXISTS knowledge_base (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    problem_keyword VARCHAR(100) NOT NULL UNIQUE,
    solution LONGTEXT NOT NULL,
    category VARCHAR(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Insert Sample Knowledge Base Data (Default Seeding)
INSERT INTO knowledge_base (problem_keyword, solution, category) VALUES
('wifi', 'Connect to the office SSID network and authenticate using your Active Directory login credentials. If authentication fails, reset your AD password.', 'Network Problem'),
('password', 'Reset your domain password using the IT Self-Service Portal at http://identity.helpdesk.internal or contact Security Team.', 'Account Access'),
('vpn', 'Disconnect VPN, restart your GlobalProtect or Cisco AnyConnect client, verify your local internet router, and authenticate with MFA.', 'Network Problem'),
('printer', 'Check power and network cables. If print spooler is stuck, open Services.msc, stop Print Spooler, clear files in C:\\Windows\\System32\\spool\\PRINTERS, then restart Print Spooler.', 'Printer Issue'),
('excel', 'Try launching Excel in Safe Mode by holding Ctrl key while starting it. If the error continues, repair MS Office installation from Control Panel.', 'Software Issue'),
('outlook', 'Go to Control Panel > Mail > Show Profiles, and add a new profile. If it freezes, try running outlook.exe /safe or check if your mail server cache is full.', 'Software Issue')
ON DUPLICATE KEY UPDATE solution=VALUES(solution), category=VALUES(category);

-- 6. Insert Default Users (Admin & Employee)
-- Default passwords (BCrypt hashed):
-- admin / adminpassword -> $2a$10$w0f5G/bJm9q2vL3qV0qgQ.WlD6cZ10k7gE25q7K6iFjJbT.FwP4XG (approximate mapping)
-- employee / employeepassword -> $2a$10$tMh4E1H10b9Fv5d4sV8eOeG.E25q7K6iFjJbT.FwP4XG (approximate mapping)
-- Note: The Spring Boot app automatically inserts encrypted users on startup if they do not exist.
