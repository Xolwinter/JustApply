CREATE TABLE cvs (
  application_id INTEGER PRIMARY KEY REFERENCES applications (id) ON DELETE CASCADE,
  content        TEXT NOT NULL, -- JSON
  style          TEXT NOT NULL DEFAULT 'MODERN',
  accent         TEXT NOT NULL DEFAULT '#1f5c57'
);
