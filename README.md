# BOX OF ART ERP - Department Login & Security System

A secure, enterprise-grade departmental authentication system integrated into the BOX OF ART ERP application, built with **Java Spring Boot 3**, **Spring Security 6**, **MySQL**, **Thymeleaf**, **HTML5**, **CSS3**, and **Vanilla JavaScript**.

---

## Key Features & Security Architecture

1. **Departmental Login Credentials**
   - The full department name acts as the login username (for example `Finance Department`).
   - Department passwords are configured by an authorized developer before staff can log in; no shared default password is seeded.
   - Modern glassmorphic login card with overhead lamp illumination matching the design reference, integrated seamlessly with BOX OF ART ERP's emerald-and-cream design tokens (`#064B2A`, `#198A42`, `#FAF5E8`, `#DDEFC8`).
   - Supports prefill via URL query parameters (e.g., `?dept=Finance+Department`).
   - Password field equipped with a Show/Hide toggle.

2. **Direct Dashboard Access**
   - A valid department name and password grants immediate access to that department's dashboard.
   - No OTP, email code, or second verification step is required.
   - Spring Security enforces that unauthenticated users cannot access `/departments/**`.
   - 30-minute inactivity session invalidation.

3. **Developer-Controlled Password Governance**
   - Department staff and HODs cannot change departmental passwords (no self-service reset).
   - Password resets are restricted to authorized developers via a protected administration portal (`/developer/login` -> `/developer/dashboard`).
   - The developer authenticates with dedicated credentials (`ROLE_DEVELOPER`).
   - Developer resets passwords without exposing the previous password.
   - Every password reset is written to an immutable audit log (`password_reset_logs`).
   - The system dispatches an alert email to the Head of Department when a password reset occurs.
   - All passwords are encrypted with **BCrypt (cost 10)**.

---

## Seeded Accounts & Credential Setup

### 1. Authorized Developer Portal
- **URL**: `http://localhost:8080/developer/login`
- **Username**: `boxofart.developer`
- On a new database, set the `BOX_OF_ART_DEVELOPER_INITIAL_PASSWORD` environment variable before the first startup. Choose a unique, strong password and store it securely. This variable is only used when the developer account is first created.

### 2. Departmental Accounts
| Department Name | Code | Head of Department | Registered HOD Email |
| :--- | :---: | :--- | :--- |
| **ICT Department** | `ICT` | Eng. Jane Mwende | `hod.ict@boxofart.ac.ke` |
| **Finance Department** | `FIN` | Dr. Peter Kamau | `hod.finance@boxofart.ac.ke` |
| **Research and Strategy Department** | `RSD` | Dr. Samuel Otieno | `hod.research@boxofart.ac.ke` |
| **Supply Chain Department** | `SCD` | Mr. David Kimani | `hod.supplychain@boxofart.ac.ke` |
| **Human Resource Department** | `HRD` | Dr. Sarah Wanjiku | `hod.hr@boxofart.ac.ke` |
| **Marketing Department** | `MKT` | Ms. Caroline Achieng | `hod.marketing@boxofart.ac.ke` |
| **Corporation Secretary and Legal Department** | `CSL` | Mr. Joseph Mutua | `hod.legal@boxofart.ac.ke` |
| **Fund Management Department** | `FMD` | Dr. Alice Njoroge | `hod.fundmanagement@boxofart.ac.ke` |

Department passwords are not seeded. An authorized developer must set them through the Developer Portal before department users can log in. Startup does not change existing department passwords or lockout state. For installations upgrading from an earlier version, rotate any previously distributed initial passwords through the Developer Portal.

> **Dashboard mapping:** every department opens its own dashboard after login. Finance uses the finance dashboard; Fund Management uses the investment dashboard; ICT, Human Resource, Research and Strategy, Supply Chain, Marketing and Legal each have dedicated department dashboards. Unknown departments fall back to the generic dashboard.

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
Access the H2 database console at: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:boxofart_erp_db`).

---

## Verification & Testing Guide

1. **Direct Landing Page**:
   - Navigate to `http://localhost:8080/`. Click the **Dept Login** button in the top navigation or select any department card.
2. **Set a Department Password**:
   - Sign in to the Developer Portal and set an initial password for the department through the Developer Dashboard.
3. **Department Login**:
   - Go to `http://localhost:8080/auth/login` (or click a department card on the landing page).
   - Enter the exact department name (for example `Finance Department`) and the password set by the authorized developer.
   - Access is granted immediately to that department's dashboard. No OTP or verification code is requested.
4. **Developer Password Reset**:
   - Go to `http://localhost:8080/developer/login` and sign in with the configured developer account.
   - Open the Developer Dashboard. Click **Reset Password** on any department.
   - Enter a new password (min 8 chars) and submit.
   - Confirm that the department's password is reset, the HOD receives an email alert, and the action is logged in `/developer/audit-logs`.

