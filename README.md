# ÉireLaunch

ÉireLaunch is a Spring Boot web application built to connect students in Ireland with internship opportunities in one place. Students can save their profile and PDF CV once to apply in a single click, lecturers can verify with their college email to leave academic ratings, and recruiters can post and manage internship roles.

## Tech Stack

- Java 21 & Spring Boot
- Spring MVC & Thymeleaf (HTML, CSS, JavaScript)
- Spring Data JPA & H2 Database
- Spring Security (BCrypt password hashing, sessions and CSRF protection)
- Bean Validation & Apache PDFBox (for checking uploaded PDF CVs)
- JUnit 5 & MockMvc for testing

## Main Features

- **Browse & Search:** Public internship board with keyword search (by title or company) and location filtering.
- **Role-Based Accounts:** Separate sign-up and permissions for Students, Recruiters and Lecturers.
- **Student Profiles & 1-Click Apply:** Students save their course details and upload a PDF CV (up to 2 MB) once, update them anytime, and apply to open listings with one click.
- **Lecturer Reviews:** Lecturers register with an official college email address and can respond to student review requests with a 1-5 star rating and a short reference (up to 200 words).
- **Recruiter Dashboard:** Recruiters can create, edit, close, reopen and delete their own internship postings, view applicants, check average professor ratings and download CVs.

## Project Structure

Code under `src/main/java/com/example/eirelaunch/`:

- `config/` - Spring Security URL rules, login/logout setup and password encoder
- `model/` - Database entities (`AppUser`, `StudentProfile`, `Internship`, `JobApplication`, `ProfessorReview`, `Role`) and view models
- `form/` - Form classes with validation rules for user input
- `repository/` - Spring Data JPA interfaces for database queries
- `service/` - Business logic, ownership checks and PDF validation
- `controller/` - Controllers handling web routes and custom error pages

Frontend templates and styling are in `src/main/resources/templates/` and `src/main/resources/static/`.

## Running the Project Locally

Make sure Java 21 is installed, then run from the project root:

```bash
./mvnw spring-boot:run
```

Open `http://localhost:8080` in your browser. Local data is saved automatically to `./data/eirelaunch`.

## Running Tests

```bash
./mvnw test
```

Tests run against an in-memory H2 database so local saved data is not affected.

## Deployment Configuration

`src/main/resources/application.properties` supports environment variables for running outside local development:

- `PORT` - Server port (default: `8080`)
- `DB_URL` - Database JDBC URL (default: `jdbc:h2:file:./data/eirelaunch`)
- `DB_USERNAME` - Database username
- `DB_PASSWORD` - Database password
- `DB_DDL_AUTO` - Hibernate schema setting (default: `update`, use `validate` in production)


