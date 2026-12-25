CREATE TABLE experiences (
  id           INTEGER PRIMARY KEY,
  kind         TEXT NOT NULL,
  title        TEXT NOT NULL,
  organisation TEXT NOT NULL,
  location     TEXT NOT NULL,
  start        TEXT NOT NULL, -- YYYY-MM or YYYY
  "end"        TEXT NOT NULL, -- empty when ongoing
  raw          TEXT NOT NULL  -- the person's own words, never changed by the app
);

CREATE TABLE facts (
  id            INTEGER PRIMARY KEY,
  experience_id INTEGER NOT NULL REFERENCES experiences (id) ON DELETE CASCADE,
  category      TEXT NOT NULL,
  text          TEXT NOT NULL,
  quote         TEXT NOT NULL,    -- the passage that supports the fact
  grounded      INTEGER NOT NULL, -- 1 when the person wrote it, or when the quote was found in their words
  status        TEXT NOT NULL
);
CREATE INDEX facts_by_experience ON facts (experience_id);
