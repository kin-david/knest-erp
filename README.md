# KNEST ERP - Department Login & Security System

A secure, enterprise-grade departmental authentication system integrated into the KNEST ERP application, built with **Java Spring Boot 3**, **Spring Security 6**, **MySQL**, **Thymeleaf**, **HTML5**, **CSS3**, and **Vanilla JavaScript**.

---

## Key Features & Security Architecture

1. **Departmental Login Credentials**
   - Department name acts as the login username (e.g. `Finance`, `ICT & Computing Services`, `Human Resources`).
   - Unique departmental passwords managed and provisioned exclusively by authorized developers.
   - Modern glassmorphic login card with overhead lamp illumination matching the design reference, integrated seamlessly with KNEST ERP's emerald-and-cream design tokens (`#064B2A`, `#198A42`, `#FAF5E8`, `#DDEFC8`).
   - Supports prefill via URL query parameters (e.g., `?dept=Finance`).
   - Password field equipped with a Show/Hide toggle.

2. **Weekly OTP Verification Layer (7-Day Rule)**
   - When a department logs in, the backend checks `last_otp_verified_at`.
   - If verified within the last 7 days, direct access to the dashboard is granted.
   - If 7 days have elapsed (or first-time login), weekly verification is enforced.
   - Generates a cryptographically strong 6-digit OTP using `SecureRandom`.
   - Transmits OTP exclusively to the registered Head of Department (HOD) email address.
   - 5-minute single-use expiry with lockout after 5 failed attempts.
   - 60-second rate-limited cooldown between OTP resend requests (maximum 3 resends per session).
   - Email masking on the frontend (`p***u@knest.ac.ke`) to prevent sensitive data disclosure.
   - OTP code is never exposed to the client-side JavaScript.

3. **Developer-Controlled Password Governance**
   - Department staff and HODs cannot change departmental passwords (no self-service reset).
   - Password resets are restricted to authorized developers via a protected administration portal (`/developer/login` -> `/developer/dashboard`).
   - The developer authenticates with dedicated credentials (`ROLE_DEVELOPER`).
   - Developer resets passwords without exposing the previous password.
   - Every password reset is written to an immutable audit log (`password_reset_logs`).
   - The system dispatches an alert email to the Head of Department when a password reset occurs.
   - All passwords are encrypted with **BCrypt (cost 10)**.

4. **Session & Direct URL Access Protection**
   - Spring Security enforces that unauthenticated users cannot access `/departments/**`.
   - `DepartmentOtpSessionFilter` intercepts requests to ensure weekly OTP verification has been completed before access is granted.
   - Users cannot bypass OTP verification by directly entering dashboard URLs.
   - 30-minute inactivity session invalidation.

---

## Pre-Configured Accounts & Default Credentials

### 1. Authorized Developer Portal
- **URL**: `http://localhost:8080/developer/login`
- **Username**: `knest.developer`
- **Password**: `DevKNEST#2026!`

### 2. Departmental Accounts
| Department Name | Code | Head of Department | Registered HOD Email | Initial Password |
| :--- | :---: | :--- | :--- | :--- |
| **Finance** | `FIN` | Dr. Peter Kamau | `hod.finance@knest.ac.ke` | `Finance#KNEST2026` |
| **ICT & Computing Services** | `ICT` | Eng. Jane Mwende | `hod.ict@knest.ac.ke` | `ICT#KNEST2026` |
| **Procurement & Supply Chain** | `PROC` | Mr. David Kimani | `hod.procurement@knest.ac.ke` | `Procurement#KNEST2026` |
| **Human Resources** | `HR` | Dr. Sarah Wanjiku | `hod.hr@knest.ac.ke` | `HR#KNEST2026` |
| **Research and Strategy Department** | `RSD` | Dr. Samuel Otieno | `hod.research@knest.ac.ke` | `Research#KNEST2026` |
| **Fund Management Department** | `FMD` | Dr. Alice Njoroge | `hod.fundmanagement@knest.ac.ke` | `FundMgmt#KNEST2026` |
| **Marketing Department** | `MKT` | Ms. Caroline Achieng | `hod.marketing@knest.ac.ke` | `Marketing#KNEST2026` |

> **Dashboard mapping:** `Finance Department` (FIN) opens the finance dashboard, and `Fund Management Department` (FMD) opens the investment dashboard.

---

## Running the Application

**Prerequisite:** Java 25 LTS (JDK 25) and Maven 3.6.3 or later.

### Option A: Running with Local MySQL
1. Ensure MySQL is running on port `3306`.
2. Configure credentials in `src/main/resources/application.yml` or via environment variables (`SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).
3. Execute:
   ```bash
   mvn spring-boot:run
   ```

### Option B: Running with In-Memory H2 (Quick Testing / Offline)
To run instantly without needing a local MySQL server:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
Access the H2 database console at: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:knest_erp_db`).

---

## Verification & Testing Guide

1. **Direct Landing Page**:
   - Navigate to `http://localhost:8080/`. Click the **Dept Login** button in the top navigation or select any department card.
2. **First-Time Weekly OTP Flow**:
   - Go to `http://localhost:8080/auth/login`. Enter department name `Finance` and password `Finance#KNEST2026`.
   - The backend detects that OTP verification is required (> 7 days).
   - A 6-digit OTP is generated and dispatched to `hod.finance@knest.ac.ke`.
   - (If SMTP is not configured, check the application console where the email notification banner is clearly printed).
   - Enter the 6 digits on the OTP screen. Access is granted to the Finance Dashboard.
3. **Subsequent Logins within 7 Days**:
   - Log out, then log in again with `Finance` and `Finance#KNEST2026`.
   - Because `last_otp_verified_at` was set today (< 7 days ago), the system grants direct dashboard access without requesting OTP!
4. **Developer Password Reset**:
   - Go to `http://localhost:8080/developer/login`. Sign in as `knest.developer` / `DevKNEST#2026!`.
   - Open the Developer Dashboard. Click **Reset Password** on any department.
   - Enter a new password (min 8 chars) and submit.
   - Confirm that the department's password is reset, the HOD receives an email alert, and the action is logged in `/developer/audit-logs`.

