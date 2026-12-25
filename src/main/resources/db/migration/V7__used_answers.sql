-- 1 once the AI has read the answer. Lets the app say when answers still have to become facts.
ALTER TABLE questions ADD COLUMN used INTEGER NOT NULL DEFAULT 0;
