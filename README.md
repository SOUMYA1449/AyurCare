# AyurCare – Ayurvedic Clinic Portal

A starter full-stack clinic enquiry/consultation portal built with Java 21, Spring Boot, Spring Security, MySQL, HTML, CSS, Bootstrap 5 and vanilla JavaScript.

## Features
- Responsive landing page and navbar.
- User registration with BCrypt password hashing.
- Session-based sign-in and sign-out.
- CSRF protection using Spring Security's cookie token repository.
- Authenticated consultation submission.
- Optional prescription/report upload (PDF/JPG/PNG, 5 MB limit).
- Consultation records stored against the signed-in user.
- Each user can list only their own consultation submissions via `GET /api/consultations`.

## Requirements
- JDK 21
- Maven 3.9+
- MySQL 8+

## 1. Create the database
You can let the JDBC URL create the database automatically if the MySQL user has permission. Otherwise run:

```sql
CREATE DATABASE ayurcare_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

## 2. Configure database credentials
Edit `src/main/resources/application.properties`, or set environment variables:

Windows PowerShell:
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/ayurcare_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

Linux/macOS:
```bash
export DB_URL='jdbc:mysql://localhost:3306/ayurcare_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export DB_USERNAME='root'
export DB_PASSWORD='your_mysql_password'
```

The default development password in `application.properties` is `root`. Change it before running if your local MySQL differs. Do not commit real credentials.

## 3. Run
From the project root:

```bash
mvn clean spring-boot:run
```

Open:
- Home: http://localhost:8080/
- Sign up: http://localhost:8080/signup.html
- Sign in: http://localhost:8080/signin.html
- Consultation: http://localhost:8080/consult.html

## API overview
| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/api/auth/csrf` | Public | Initialize CSRF cookie |
| POST | `/api/auth/signup` | Public | Create account |
| POST | `/api/auth/signin` | Public | Authenticate and create session |
| GET | `/api/auth/me` | Signed in | Current account |
| POST | `/api/auth/signout` | Signed in | Invalidate session |
| POST | `/api/consultations` | Signed in | Submit multipart consultation |
| GET | `/api/consultations` | Signed in | List own submissions |

Sign-up JSON:
```json
{
  "fullName": "Aarav Sharma",
  "email": "aarav@example.com",
  "phone": "9876543210",
  "password": "ChangeMe123"
}
```

Consultation multipart fields:
`patientName`, `patientPhone`, `age`, `gender`, `concern`, optional `allergies`, optional `prescription`.

## File upload handling
Files are stored in the `uploads/` directory (configurable with `UPLOAD_DIR`). The database stores the original name and generated storage name. The original filename is never used as the storage path. Uploaded files are not publicly served. For production, use private object storage or a private mounted volume, inspect actual file signatures (not only browser MIME type), add malware scanning, backups, retention/deletion policies and an authenticated download endpoint.

## Important before real clinic use
This is a functional starter, not a production-certified medical records system. Before collecting real patient information:
- Deploy only over HTTPS; use secure, HttpOnly, SameSite session cookies and appropriate reverse-proxy settings.
- Add consent/privacy notice, retention and deletion policies, access audit logs, backups and restricted staff/admin roles.
- Validate uploaded file content signatures and scan uploads for malware.
- Add rate limiting, email verification, password reset and account lockout protections.
- Avoid collecting unnecessary health data; restrict database and filesystem access.
- Have the clinic review legal/privacy obligations and clinical wording. This portal does not diagnose or recommend medicines.
- Configure production secrets outside source control and replace `ddl-auto=update` with managed database migrations.

## Project structure
```text
AyurCare/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/ayurcare/
    │   ├── AyurCareApplication.java
    │   ├── config/SecurityConfig.java
    │   ├── controller/
    │   │   ├── AuthController.java
    │   │   └── ConsultationController.java
    │   ├── dto/
    │   │   ├── SigninRequest.java
    │   │   └── SignupRequest.java
    │   ├── entity/
    │   │   ├── User.java
    │   │   └── Consultation.java
    │   ├── repository/
    │   │   ├── UserRepository.java
    │   │   └── ConsultationRepository.java
    │   └── service/FileStorageService.java
    └── resources/
        ├── application.properties
        └── static/
            ├── index.html
            ├── signin.html
            ├── signup.html
            ├── consult.html
            ├── css/style.css
            └── js/app.js
```
