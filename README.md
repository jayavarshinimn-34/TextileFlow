# TextileFlow

Brand-new, standalone full-stack textile and handloom production operations platform built with **Core Java 21**, **Spring Boot**, **Hibernate ORM / Spring Data JPA**, **MySQL**, and **HTML / CSS / JavaScript** in a **Deep Navy + Tech Teal + Cloud Grey** theme.

## Isolation Details
- **Project Directory:** `C:\Users\jayav\.gemini\antigravity\scratch\TextileFlow`
- **Database Name:** `textileflow_portal` (separate `tf_*` Hibernate tables)
- **Server Port:** `8085` (avoids any clash with processes on `8080`)

## Running Locally
1. Ensure MySQL 8 is running on `localhost:3306`.
2. Credentials in `src/main/resources/application.properties` default to `root` / `Handloom@123` (override with `DB_USER` / `DB_PASSWORD` / `DB_URL` if needed).
3. Start the application:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
4. Open `http://localhost:8085`.

## Demo Credentials (Password: `password123`)
- **Admin:** `admin@example.com`
- **Dyer (Worker):** `meena@example.com`
- **Weaver (Worker):** `ravi@example.com`
- **Weaver (Worker):** `kavitha@example.com`
- **Supplier (Worker):** `suresh@example.com`
- **Garment unit (Worker):** `lakshmi@example.com`
- **Retailer (Worker):** `anand@example.com`
