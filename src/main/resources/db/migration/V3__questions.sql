CREATE TABLE questions (
  id            INTEGER PRIMARY KEY,
  experience_id INTEGER NOT NULL REFERENCES experiences (id) ON DELETE CASCADE,
  question      TEXT NOT NULL,
  why           TEXT NOT NULL,
  answer        TEXT NOT NULL,
  status        TEXT NOT NULL
);
CREATE INDEX questions_by_experience ON questions (experience_id);
