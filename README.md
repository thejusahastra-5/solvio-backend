# SOLVIO Backend

**SOLVIO â€” Every Need. One Platform.**

Java Spring Boot + Spring Security (JWT) + Spring Data JPA + MySQL (`solvio_db`) backend powering SOLVIO.

## Prerequisites
- Java 25 LTS
- MySQL 8.0+ (`solvio_db` schema)
- Maven Wrapper (`.\mvnw.cmd` on Windows, `./mvnw` on Linux/macOS)

## Local Development

1. Configure environment variables or copy `.env.example` values into your shell environment (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`).
2. Run tests:
   ```powershell
   .\mvnw.cmd test
   ```
3. Start the API server:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
4. Build executable JAR:
   ```powershell
   .\mvnw.cmd -DskipTests package
   ```

## External Integrations (Environment-Configured)
- **Google OAuth**: Set `GOOGLE_CLIENT_ID` (`solvio.oauth.google.client-id`) to enable live Google Sign-In verification.
- **Password Reset Email (OTP)**: Set `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` to enable live SMTP delivery.
- **Payment Readiness**: Set `PAYMENT_GATEWAY_PROVIDER`, `PAYMENT_KEY_ID`, `PAYMENT_KEY_SECRET`, `PAYMENT_CURRENCY` when connecting a live payment gateway. No card numbers are stored or processed directly by SOLVIO.

See `c:\sts\solvio-frontend\DEPLOYMENT.md` and `c:\sts\solvio-frontend\API_DOCS.md` for full deployment instructions and endpoint contracts.

