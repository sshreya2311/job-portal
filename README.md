# Job Portal Backend

REST API for a job portal with two roles (Candidate and Recruiter), built with Spring Boot.

> Work in progress. Status: **Day 1 - project setup and data model**

## Tech stack
Java 17, Spring Boot 3.3, Spring Data JPA, MySQL, Lombok, Maven
(coming: Spring Security + JWT, Swagger, JUnit/Mockito, Docker, Gemini API)

## Run locally (IntelliJ IDEA)

1. Make sure MySQL is running on `localhost:3306`.
2. Open the folder in IntelliJ: **File > Open** and select the `jobportal` folder (the one with `pom.xml`). Let Maven finish importing.
3. Enable annotation processing for Lombok: **Settings > Build, Execution, Deployment > Compiler > Annotation Processors > Enable annotation processing**.
4. Set environment variables in the run configuration (**Run > Edit Configurations > Environment variables**):
   ```
   DB_USERNAME=root;DB_PASSWORD=your_mysql_password
   ```
5. Run `JobPortalApplication`.
6. Check: `GET http://localhost:8080/api/health` returns `{"status":"UP","service":"jobportal"}`.

The database `jobportal` and its tables are created automatically on first start.

## Data model

| Table | Purpose |
|---|---|
| `users` | Candidates and recruiters (role enum) |
| `jobs` | Job postings, each owned by a recruiter |
| `applications` | A candidate's application to a job (unique per job + candidate) |

## Package structure

```
com.jobportal
 ├── controller   REST endpoints
 ├── service      business logic
 ├── repository   Spring Data JPA repositories
 ├── dto          request/response objects
 ├── entity       JPA entities
 ├── security     JWT filter and utilities (Day 2)
 ├── config       configuration classes
 └── exception    custom exceptions and global handler
```
