# Interview Notes (fill in at the end of each day)

Write 3-5 lines per day in your own words. This becomes your interview prep.

## Day 1 - Setup, entities, repositories
- Why `FetchType.LAZY` on `@ManyToOne`? (avoids loading related rows you don't need; helps prevent N+1)
- Why a unique constraint on (job_id, candidate_id)? (stops duplicate applications at the DB level)
- Why `@Enumerated(EnumType.STRING)` instead of ORDINAL? (safe if enum order changes)
- Why `spring.jpa.open-in-view=false`? (keeps DB sessions out of the view layer)
- Why environment variables for DB credentials? (secrets never go in Git)

## Day 2 -
## Day 2: Authentication & Authorization

### 1. Why is JWT stateless?
JWT is stateless because the server doesn't need to store session information.
The client sends the token with every request, and the server validates it.

### 2. Why BCrypt instead of SHA-256?
BCrypt is designed for password hashing. It uses salting and is intentionally
slow, making brute-force attacks harder. SHA-256 is a fast general-purpose
hashing algorithm and is not suitable for directly storing passwords.

### 3. Difference between 401 and 403
- 401 Unauthorized: The user is not authenticated or has an invalid token.
- 403 Forbidden: The user is authenticated but doesn't have permission.

### 4. What is OncePerRequestFilter?
It is a Spring Security filter designed to execute once per request dispatch.
We use it to extract and validate JWT tokens and authenticate users.

## Day 3 -
### 1.N+1 Problem-Imagine your Job Portal has 10 jobs posted by different recruiters so
- 1 query to fetch jobs.
- 10 additional queries to fetch recruiters.
### 2.How does @EntityGraph help?
This reduces unnecessary database queries.
### 3.Hard Delete:
- Permanently removes the job from the database.
- Application records referencing that job may cause foreign-key constraint problems.
- Historical information can be lost.
  ### 4.Soft Delete:
- Doesn't permanently remove the job.
- Just changes active from true to false.
- Preserves application history.
### 5.@PreAuthorize vs URL-Based Security
Both are used to protect APIs, but they work at different levels.
### 6."We use DTOs to transfer only the required data between the backend
and client instead of exposing database entities directly.
This improves security, maintainability and separation of concerns."
### 7.Pagination: Fetches records in smaller pages instead of loading everything at once.

## Day 4: Advanced Job Search

### Concepts Learned

1. **JPA Specifications:** Used for dynamic queries with optional filters such as location, skills, experience and keyword.

2. **Derived Query Methods:** Spring Data JPA generates queries based on method names.

3. **@Query:** Used to write custom JPQL or native SQL queries.

4. **LIKE Operator:** `LIKE '%keyword%'` can cause full table scans because a normal B-tree index cannot efficiently handle a leading wildcard.

5. **Sort Whitelist:** Restricts sorting to approved fields to prevent invalid or unintended sorting requests.

6. **Stable Pagination:** Uses a unique ID as a tie-breaker to maintain consistent ordering across pages.

7. **Page Size Limit:** Caps page size at 50 to prevent unnecessarily large database queries.

### APIs Implemented

- Keyword search
- Location filtering
- Skill filtering with exact skill matching
- Multiple skill filtering
- Experience filtering
- Combined filters
- Dynamic sorting
- Pagination
### Day 5-
1. Why UUID filenames? Prevent filename collisions and overwriting.
2. Why validate PDF magic bytes? File extensions and MIME types can be spoofed.
3. What if database insertion fails after file upload? Delete the uploaded file to prevent orphan files.
4. Why use cloud storage in production? Local files may disappear when a hosting service redeploys.

### Day 6-
1. Object-level authorization: Checks whether a user owns a particular resource, not just whether they have the correct role.
2. State machine: Controls valid application status transitions, such as APPLIED → SHORTLISTED → REJECTED.
3. PATCH vs PUT: PATCH updates a specific part of a resource; PUT replaces the resource.
4. 409 Conflict: Used when a request conflicts with the current state, such as attempting an invalid status transition.

### Day 7-
1. Why use @RestControllerAdvice instead of try-catch in every controller?
   It centralizes exception handling, avoids duplicate code and keeps controllers clean.

2. Why don't security filter errors reach @RestControllerAdvice?
   Security filters execute before requests reach controllers, so authentication and authorization errors need to be handled in the security configuration.

3. Why hide internal details in a 500 response?
   To prevent exposing sensitive information such as database details, stack traces and internal implementation.

4. Difference between 401 and 403?
- 401: User is not authenticated.
- 403: User is authenticated but doesn't have permission.

### 1. Why use a multi-stage Docker build?

A multi-stage Docker build separates the build environment from the runtime environment.

- The first stage uses Maven and JDK to compile the application and create the JAR file.
- The second stage uses a lightweight Java runtime image to run the application.

**Benefits:**
- Smaller Docker image.
- Less unnecessary software.
- Better security.
- Faster deployment.

### 2. Why pass secrets through environment variables?

Secrets such as database passwords, JWT secrets and Gemini API keys should not be hardcoded into the source code.

Environment variables allow us to provide sensitive configuration separately from the application code.

**Benefits:**
- Protects sensitive information.
- Prevents accidental exposure on GitHub.
- Makes configuration easier across development and production environments.

### 3. Why use Docker volumes for uploads and MySQL data?

Docker containers are replaceable. When a container is removed, its internal data may be lost.

Docker volumes provide persistent storage outside the container lifecycle.

- **MySQL volume:** Preserves users, jobs and applications even after restarting or replacing the database container.
- **Uploads volume:** Preserves uploaded PDF resumes even after restarting or replacing the application container.

**Benefit:** Data remains safe across container restarts and redeployments.