ALTER TABLE applications
    ADD COLUMN score_status ENUM('DONE', 'FAILED', 'PENDING') NOT NULL DEFAULT 'PENDING';

-- rows created before this change were already scored (or had failed)
UPDATE applications
SET score_status = CASE WHEN match_score IS NULL THEN 'FAILED' ELSE 'DONE' END;
