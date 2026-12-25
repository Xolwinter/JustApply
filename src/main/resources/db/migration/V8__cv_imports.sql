-- A CV being imported. Deleted once its experiences have joined the library.
CREATE TABLE cv_imports (
  id    INTEGER PRIMARY KEY,
  text  TEXT NOT NULL,
  found TEXT -- JSON, null until the AI has read the text
);
