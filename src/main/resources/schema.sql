-- =============================================================================
-- BOX OF ART ERP: Department Login & Security System Database Schema
-- Compatible with MySQL 8.0+ and H2 MySQL Mode
-- =============================================================================

CREATE TABLE IF NOT EXISTS departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    code VARCHAR(20) NOT NULL UNIQUE,
    hod_name VARCHAR(150) NOT NULL,
    hod_email VARCHAR(180) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS department_credentials (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    locked_at TIMESTAMP NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dept_cred_dept FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS developers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'ROLE_DEVELOPER',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS password_reset_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    developer_username VARCHAR(100) NOT NULL,
    reset_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ip_address VARCHAR(45) NULL,
    hod_notified_email VARCHAR(180) NOT NULL,
    email_notification_sent BOOLEAN NOT NULL DEFAULT FALSE,
    notes VARCHAR(500) NULL,
    CONSTRAINT fk_pwd_reset_dept FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS auth_audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_name VARCHAR(120) NULL,
    actor_username VARCHAR(100) NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    status VARCHAR(30) NOT NULL,
    ip_address VARCHAR(45) NULL,
    user_agent VARCHAR(300) NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    details VARCHAR(1000) NULL
);

-- =============================================================================
-- SHARED PORTAL: Admin website content, visitor orders, messages and activity
-- One database backs both the admin workspace and the public BOX OF ART website.
-- =============================================================================

CREATE TABLE IF NOT EXISTS portal_content (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    content_kind VARCHAR(40) NOT NULL,
    content_key VARCHAR(120) NOT NULL,
    payload_json TEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NULL,
    UNIQUE KEY uq_portal_content_kind_key (content_kind, content_key)
);

CREATE TABLE IF NOT EXISTS portal_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(150) NOT NULL,
    customer_email VARCHAR(180) NOT NULL,
    customer_phone VARCHAR(60) NULL,
    items_json TEXT NULL,
    total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(40) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NULL
);

CREATE TABLE IF NOT EXISTS portal_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    thread_key VARCHAR(100) NOT NULL,
    user_name VARCHAR(150) NOT NULL,
    user_email VARCHAR(180) NULL,
    user_phone VARCHAR(60) NULL,
    subject VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    sender_type VARCHAR(20) NOT NULL DEFAULT 'USER',
    sender_name VARCHAR(150) NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    assigned_to VARCHAR(120) NULL,
    created_at TIMESTAMP NULL
);

CREATE TABLE IF NOT EXISTS portal_admin_users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL,
    role VARCHAR(60) NOT NULL,
    can_reply BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NULL
);

CREATE TABLE IF NOT EXISTS portal_activity_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_name VARCHAR(150) NOT NULL,
    actor_role VARCHAR(60) NULL,
    action VARCHAR(120) NOT NULL,
    resource_type VARCHAR(80) NULL,
    resource_id VARCHAR(120) NULL,
    details TEXT NULL,
    created_at TIMESTAMP NULL
);

-- Indexes for fast lookup and high performance
CREATE INDEX IF NOT EXISTS idx_dept_name ON departments(name);
CREATE INDEX IF NOT EXISTS idx_audit_timestamp ON auth_audit_logs(timestamp);
CREATE INDEX IF NOT EXISTS idx_audit_dept ON auth_audit_logs(department_name);

