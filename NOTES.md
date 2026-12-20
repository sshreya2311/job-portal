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
