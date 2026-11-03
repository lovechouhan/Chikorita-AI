-- 0001-dedupe-users.sql
--
-- Makes the `user` table satisfy the new constraint on User.email:
--     @Column(nullable = false, unique = true)
--
-- Why you need this: with ddl-auto=update, Hibernate tries to add the unique
-- index at startup. If duplicate or NULL emails already exist the ALTER fails,
-- Hibernate logs it as a WARN, and the app starts anyway WITHOUT the index.
-- Nothing looks broken and the duplicate-user bug stays possible.
--
-- READ THIS FIRST -----------------------------------------------------------
-- Memory vectors in Chroma carry userId in their metadata, and retrieval
-- filters on that metadata. This script repoints memory.user_id in MySQL but
-- CANNOT rewrite Chroma metadata, so any memory merged onto a different id
-- becomes unretrievable through the agent even though the MySQL row is fine.
--
-- For pre-beta test data the cleaner option is to drop and recreate jarvi_db
-- and delete the jarvi_memory / jarvi_docs Chroma collections. See
-- PHASE0_NOTES.md. Only use this script if you want to keep existing data and
-- accept re-embedding the merged memories afterwards.
-- ---------------------------------------------------------------------------
--
-- Usage:  mysql -u root -p jarvi_db < db/0001-dedupe-users.sql
-- Take a dump first:  mysqldump -u root -p jarvi_db > jarvi_db_backup.sql

USE jarvi_db;

-- ---------------------------------------------------------------------------
-- STEP 1 - inspect. Run this on its own first and look at the output.
-- ---------------------------------------------------------------------------

-- Duplicate emails (case- and whitespace-insensitive, matching
-- findByEmailIgnoreCase plus the trim() the service now applies):
SELECT LOWER(TRIM(email)) AS normalized_email,
       COUNT(*)           AS row_count,
       GROUP_CONCAT(id ORDER BY id) AS ids
FROM `user`
WHERE email IS NOT NULL AND TRIM(email) <> ''
GROUP BY LOWER(TRIM(email))
HAVING COUNT(*) > 1;

-- Rows with no usable email. These cannot be merged - there is nothing to
-- merge them ON. Decide manually: give them a real email, or delete them.
SELECT id, name, email
FROM `user`
WHERE email IS NULL OR TRIM(email) = '';

-- ---------------------------------------------------------------------------
-- STEP 2 - merge duplicates onto the lowest id per email.
--
-- Lowest id = oldest account = the one most likely to own the real memories.
-- ---------------------------------------------------------------------------

START TRANSACTION;

-- Normalize first, so 'A@b.com ' and 'a@b.com' collapse to one group and the
-- surviving value matches what the service will look up from now on.
UPDATE `user`
SET email = LOWER(TRIM(email))
WHERE email IS NOT NULL AND TRIM(email) <> '';

-- Mapping of every duplicate row -> the id that survives.
-- Materialized into a temp table because MySQL will not let you SELECT from
-- the table you are UPDATING in the same statement.
DROP TEMPORARY TABLE IF EXISTS user_merge_map;
CREATE TEMPORARY TABLE user_merge_map (
    old_id BIGINT PRIMARY KEY,
    new_id BIGINT NOT NULL,
    INDEX idx_new_id (new_id)
) ENGINE = InnoDB;

INSERT INTO user_merge_map (old_id, new_id)
SELECT u.id, k.keeper_id
FROM `user` u
JOIN (
    SELECT email, MIN(id) AS keeper_id
    FROM `user`
    WHERE email IS NOT NULL AND TRIM(email) <> ''
    GROUP BY email
) k ON k.email = u.email
WHERE u.id <> k.keeper_id;

-- Repoint children onto the surviving user.
UPDATE chat_session s
JOIN user_merge_map m ON m.old_id = s.user_id
SET s.user_id = m.new_id;

-- memory.user_id is a plain Long column, not a FK, so nothing cascades here.
-- This is also the statement that desyncs Chroma - see the header note.
UPDATE `memory` mem
JOIN user_merge_map m ON m.old_id = mem.user_id
SET mem.user_id = m.new_id;

-- Now that nothing references them, drop the losers.
DELETE u FROM `user` u
JOIN user_merge_map m ON m.old_id = u.id;

COMMIT;

-- ---------------------------------------------------------------------------
-- STEP 3 - deal with unusable emails. UNCOMMENT ONE.
--
-- The unique index tolerates multiple NULLs in MySQL, but nullable = false
-- does not, so these rows must be fixed either way.
-- ---------------------------------------------------------------------------

-- Option A: they are throwaway test rows - delete them and their data.
-- DELETE FROM `memory`
--  WHERE user_id IN (SELECT id FROM `user` WHERE email IS NULL OR TRIM(email) = '');
-- DELETE FROM chat_session
--  WHERE user_id IN (SELECT id FROM `user` WHERE email IS NULL OR TRIM(email) = '');
-- DELETE FROM `user` WHERE email IS NULL OR TRIM(email) = '';

-- Option B: keep them, with a synthetic unique email so the index can build.
-- Whoever owned that row will get a NEW account on their next login, because
-- the real email will not match - their old memories stay orphaned.
-- UPDATE `user`
--    SET email = CONCAT('orphan+', id, '@local.invalid')
--  WHERE email IS NULL OR TRIM(email) = '';

-- ---------------------------------------------------------------------------
-- STEP 4 - verify. Both queries must return zero rows.
-- ---------------------------------------------------------------------------

SELECT LOWER(TRIM(email)) AS normalized_email, COUNT(*) AS row_count
FROM `user`
GROUP BY LOWER(TRIM(email))
HAVING COUNT(*) > 1;

SELECT id, name FROM `user` WHERE email IS NULL OR TRIM(email) = '';

-- Orphaned children pointing at users that no longer exist. Should also be
-- empty; if not, the merge missed something.
SELECT 'chat_session' AS tbl, s.id, s.user_id
FROM chat_session s
LEFT JOIN `user` u ON u.id = s.user_id
WHERE s.user_id IS NOT NULL AND u.id IS NULL
UNION ALL
SELECT 'memory' AS tbl, mem.id, mem.user_id
FROM `memory` mem
LEFT JOIN `user` u ON u.id = mem.user_id
WHERE mem.user_id IS NOT NULL AND u.id IS NULL;

-- ---------------------------------------------------------------------------
-- STEP 5 - start the app and confirm Hibernate actually built the index.
--
--   SHOW INDEX FROM `user`;
--
-- You want a row with Non_unique = 0 on the email column. If it is missing,
-- the ALTER still failed - re-read the startup log for
-- "GenerationTarget encountered exception accepting command".
--
-- Or add it yourself and let Hibernate find it already present:
--   ALTER TABLE `user` MODIFY email VARCHAR(255) NOT NULL;
--   ALTER TABLE `user` ADD CONSTRAINT uk_user_email UNIQUE (email);
-- ---------------------------------------------------------------------------
