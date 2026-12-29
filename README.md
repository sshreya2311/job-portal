# AI-Powered Job Portal Backend

![CI](https://github.com/sshreya2311/job-portal/actions/workflows/ci.yml/badge.svg)

A RESTful Job Portal backend built using **Java 17 and Spring Boot** with separate Candidate and Recruiter roles.

Candidates can search and apply for jobs by uploading PDF resumes. Recruiters can manage job postings, review applicants, update application statuses, and view AI-generated resume match scores powered by the Gemini API.

## Live Demo

- **Swagger UI:** https://job-portal-production-1ba9353a.up.railway.app/swagger-ui.html
- **Health Check:** https://job-portal-production-1ba9353a.up.railway.app/api/health
- **GitHub Repository:** https://github.com/sshreya2311/job-portal

> The demo runs on a free hosting plan, so the application may take some time to wake up. Uploaded resumes are stored on the local filesystem and may not survive redeployments or restarts.

## Features

### Authentication and Security
- JWT-based authentication.
- BCrypt password hashing.
- Role-based authorization for Candidates and Recruiters.
- Login rate limiting: 5 failed attempts per 15 minutes per IP/email combination.
- Job ownership and application access checks.

### Job Management
- Create, update, and deactivate job postings.
- Public job search by keyword, location, skills, and experience.
- Pagination and sorting.
- Recruiter-specific job listings.
- Soft deletion to preserve application history.

### Application Management
- Apply for jobs using PDF resumes.
- Resume file validation, including size and file signature checks.
- Duplicate application prevention at application and database levels.
- Application status workflow:
  `APPLIED → SHORTLISTED / REJECTED`
- Recruiters can review applicants and download resumes.
- Applicants can view their application history.

### AI Resume Matching
- Extracts resume text using Apache PDFBox.
- Uses the Gemini API to evaluate resume relevance against job descriptions.
- Generates a match score and explanation.
- Performs scoring asynchronously after the application transaction commits.
- Tracks scoring status using `PENDING`, `DONE`, and `FAILED`.
- Supports applicant ranking by match score.

### Engineering and Development
- Centralized exception handling and request validation.
- Flyway database migrations.
- Unit and integration tests.
- GitHub Actions CI pipeline.
- Docker and Docker Compose support.
- Swagger/OpenAPI documentation.

## Tech Stack

| Category | Technologies |
|---|---|
| Language | Java 17 |
| Backend | Spring Boot 3.3 |
| Security | Spring Security, JWT, BCrypt |
| Database | MySQL |
| ORM | Spring Data JPA, Hibernate |
| Database Migration | Flyway |
| AI Integration | Gemini API |
| PDF Processing | Apache PDFBox |
| API Documentation | Swagger / OpenAPI |
| Testing | JUnit 5, Mockito, H2 |
| Build Tool | Maven |
| Containerization | Docker, Docker Compose |
| Deployment | Railway |
| CI/CD | GitHub Actions |

## Architecture

```mermaid
flowchart TD
    Client[Client / Postman / Swagger]
    Security[JWT Filter and Spring Security]
    Controllers[REST Controllers]
    Services[Service Layer]
    Repositories[Spring Data JPA Repositories]
    DB[(MySQL Database)]
    Files[(Resume Storage)]
    Listener[Async Scoring Listener]
    Gemini[Gemini API]

    Client --> Security
    Security --> Controllers
    Controllers --> Services
    Services --> Repositories
    Repositories --> DB
    Services --> Files
    Services --> Listener
    Listener --> Files
    Listener --> Gemini
    Listener --> Repositories
```

## Key Design Decisions

- **Asynchronous AI scoring:** Resume scoring happens after the application transaction commits, so candidates do not have to wait for the Gemini API response.
- **Transaction management:** External AI API calls are performed outside the database transaction.
- **Targeted score updates:** `@DynamicUpdate` helps prevent scoring updates from overwriting unrelated application changes.
- **Soft deletion:** Deactivating a job preserves existing application history.
- **Database migrations:** Flyway manages schema changes instead of relying on automatic Hibernate schema updates.

## Known Limitations

- AI scoring events are held in memory. If the application restarts during scoring, an application may remain `PENDING`.
- Login rate limiting uses in-memory storage and is not shared across multiple application instances.
- Resume files are stored on the local filesystem rather than persistent cloud storage.
- The free deployment environment may experience cold starts.

## Getting Started

### Prerequisites

- Java 17
- Maven
- MySQL
- Docker and Docker Compose (for the Docker setup)

### Run with Docker

Clone the repository:

```bash
git clone https://github.com/sshreya2311/job-portal.git
cd job-portal
```

Create your environment file:

```bash
cp .env.example .env
```

Configure the required environment variables in `.env`.

Start the application:

```bash
docker compose up --build
```

Open Swagger UI:

```text
http://localhost:8080/swagger-ui.html
```

### Run Without Docker

1. Install Java 17, Maven, and MySQL.
2. Create a MySQL database.
3. Configure the required environment variables.
4. Run the application:

```bash
mvn spring-boot:run
```

Flyway automatically applies database migrations when the application starts.

### Environment Variables

| Variable | Required | Description |
|---|---|---|
| `JWT_SECRET` | Yes | JWT signing secret (32+ characters) |
| `DB_PASSWORD` | Yes | MySQL password |
| `DB_URL` | No | Database connection URL |
| `DB_USERNAME` | No | Database username; defaults to `root` |
| `GEMINI_API_KEY` | No | Gemini API key for AI scoring |
| `GEMINI_MODEL` | No | Gemini model configuration |
| `UPLOAD_DIR` | No | Resume storage directory; defaults to `uploads` |

Never commit your `.env` file or expose API keys and secrets.

## API Endpoints

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register a user |
| POST | `/api/auth/login` | Public | Authenticate and receive JWT |
| GET | `/api/me` | Authenticated | Get current user |
| GET | `/api/health` | Public | Health check |
| GET | `/api/jobs` | Public | Search jobs |
| GET | `/api/jobs/{id}` | Public | Get job details |
| POST | `/api/jobs` | Recruiter | Create a job |
| PUT | `/api/jobs/{id}` | Job owner | Update a job |
| DELETE | `/api/jobs/{id}` | Job owner | Deactivate a job |
| GET | `/api/recruiter/jobs` | Recruiter | View own job postings |
| POST | `/api/jobs/{id}/apply` | Candidate | Apply with PDF resume |
| GET | `/api/applications/me` | Candidate | View own applications |
| GET | `/api/jobs/{id}/applications` | Job owner | View applicants and rankings |
| PATCH | `/api/applications/{id}/status` | Job owner | Update application status |
| GET | `/api/applications/{id}/resume` | Applicant or job owner | Download resume |

For applicant ranking, use:

```text
GET /api/jobs/{id}/applications?sortBy=matchScore
```

## API Testing

A Postman collection is included in the repository:

**[Job Portal Postman Collection](./job-portal.postman_collection.json)**

Import it into Postman to test authentication, job management, applications, resume uploads, and recruiter workflows.

You can also explore and test the APIs using the live Swagger UI.

## Running Tests

Run the test suite using:

```bash
mvn test
```

GitHub Actions automatically runs tests on pushes and pull requests.

## Author

**Shreya Srivastava**

B.Tech Computer Science Engineering

GitHub: https://github.com/sshreya2311