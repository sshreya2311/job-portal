# Interview Notes (fill in at the end of each day)

Write 3-5 lines per day in your own words. This becomes your interview prep.

## Day 1 - Setup, entities, repositories
- Why `FetchType.LAZY` on `@ManyToOne`? (avoids loading related rows you don't need; helps prevent N+1)
- Why a unique constraint on (job_id, candidate_id)? (stops duplicate applications at the DB level)
- Why `@Enumerated(EnumType.STRING)` instead of ORDINAL? (safe if enum order changes)
- Why `spring.jpa.open-in-view=false`? (keeps DB sessions out of the view layer)
- Why environment variables for DB credentials? (secrets never go in Git)

## Day 2 -

## Day 3 -
