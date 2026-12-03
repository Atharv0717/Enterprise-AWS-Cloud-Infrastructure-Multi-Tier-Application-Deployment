-- Company Vault demo database
-- MySQL 8.x / AWS RDS MySQL
-- All records are fictional demo data. Do not use for real employee/payroll data.
-- Import with MySQL Workbench, or: mysql -u root -p < database/company_vault_schema.sql

CREATE DATABASE IF NOT EXISTS emsdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE emsdb;

CREATE TABLE IF NOT EXISTS employees (
  id BIGINT NOT NULL AUTO_INCREMENT,
  first_name VARCHAR(60) NOT NULL,
  last_name VARCHAR(60) NOT NULL,
  email VARCHAR(255) NOT NULL,
  department VARCHAR(255) NOT NULL,
  job_title VARCHAR(255) NOT NULL,
  salary DECIMAL(19,2) NOT NULL,
  join_date DATE NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_employees_email (email)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS stored_documents (
  id BIGINT NOT NULL AUTO_INCREMENT,
  original_name VARCHAR(255) NOT NULL,
  storage_name VARCHAR(255) NOT NULL,
  category VARCHAR(255) NOT NULL,
  uploaded_by VARCHAR(255) NOT NULL,
  content_type VARCHAR(255) NOT NULL,
  size_bytes BIGINT NOT NULL,
  uploaded_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uk_stored_documents_storage_name (storage_name),
  KEY idx_stored_documents_category (category),
  KEY idx_stored_documents_uploaded_by (uploaded_by),
  KEY idx_stored_documents_uploaded_at (uploaded_at)
) ENGINE=InnoDB;

-- 15 fictional employees. INSERT IGNORE keeps re-imports from failing on duplicate emails.
INSERT IGNORE INTO employees (first_name, last_name, email, department, job_title, salary, join_date) VALUES
('Aarav','Kulkarni','aarav.kulkarni@example.com','Engineering','Cloud Engineer',850000.00,'2023-06-12'),
('Isha','Deshmukh','isha.deshmukh@example.com','Engineering','DevOps Engineer',920000.00,'2022-09-05'),
('Rohan','Patil','rohan.patil@example.com','Human Resources','HR Manager',780000.00,'2021-01-18'),
('Neha','Joshi','neha.joshi@example.com','Finance','Accounts Analyst',640000.00,'2024-02-01'),
('Vikram','More','vikram.more@example.com','Sales','Sales Lead',710000.00,'2020-11-23'),
('Sneha','Pawar','sneha.pawar@example.com','Design','UI Designer',690000.00,'2023-03-09'),
('Aditya','Shinde','aditya.shinde@example.com','Engineering','Backend Developer',880000.00,'2022-04-27'),
('Pooja','Bhosale','pooja.bhosale@example.com','Support','Support Engineer',560000.00,'2024-07-15'),
('Kabir','Jadhav','kabir.jadhav@example.com','IT','System Administrator',730000.00,'2022-08-11'),
('Ananya','Kale','ananya.kale@example.com','Finance','Payroll Specialist',610000.00,'2023-10-02'),
('Om','Chavan','om.chavan@example.com','Engineering','Java Developer',820000.00,'2021-12-06'),
('Meera','Gokhale','meera.gokhale@example.com','Human Resources','HR Executive',590000.00,'2024-01-22'),
('Sahil','Naik','sahil.naik@example.com','Sales','Account Executive',670000.00,'2022-05-16'),
('Diya','Salunkhe','diya.salunkhe@example.com','Marketing','Marketing Analyst',620000.00,'2023-08-14'),
('Arjun','Desai','arjun.desai@example.com','Operations','Operations Coordinator',580000.00,'2024-04-08');

-- 10 demo document metadata records. Matching harmless placeholder files are in uploads/.
INSERT IGNORE INTO stored_documents
(original_name, storage_name, category, uploaded_by, content_type, size_bytes, uploaded_at) VALUES
('demo-invoice-001.txt','demo-invoice-001.txt','Invoice','aarav.kulkarni@example.com','text/plain',120,'2026-01-05 10:15:00'),
('demo-report-q1.txt','demo-report-q1.txt','Report','isha.deshmukh@example.com','text/plain',135,'2026-02-10 11:30:00'),
('demo-payslip-jan.txt','demo-payslip-jan.txt','Payslip','neha.joshi@example.com','text/plain',115,'2026-02-28 09:00:00'),
('demo-hr-policy.txt','demo-hr-policy.txt','HR Document','rohan.patil@example.com','text/plain',128,'2026-03-02 14:10:00'),
('demo-backup-log.txt','demo-backup-log.txt','Backup','kabir.jadhav@example.com','text/plain',122,'2026-03-08 16:45:00'),
('demo-project-notes.txt','demo-project-notes.txt','Report','om.chavan@example.com','text/plain',119,'2026-03-12 12:00:00'),
('demo-payslip-feb.txt','demo-payslip-feb.txt','Payslip','ananya.kale@example.com','text/plain',117,'2026-03-31 09:00:00'),
('demo-expense-summary.txt','demo-expense-summary.txt','Invoice','vikram.more@example.com','text/plain',124,'2026-04-04 10:25:00'),
('demo-onboarding-checklist.txt','demo-onboarding-checklist.txt','HR Document','meera.gokhale@example.com','text/plain',126,'2026-04-11 13:20:00'),
('demo-system-status.txt','demo-system-status.txt','Backup','kabir.jadhav@example.com','text/plain',121,'2026-04-18 17:00:00');
