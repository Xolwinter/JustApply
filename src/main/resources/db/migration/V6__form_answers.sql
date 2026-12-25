ALTER TABLE applications ADD COLUMN url TEXT NOT NULL DEFAULT '';
ALTER TABLE applications ADD COLUMN needs TEXT; -- null until the person has chosen

-- What each job website asked for last time.
CREATE TABLE sites (
  site  TEXT PRIMARY KEY,
  needs TEXT NOT NULL
);

CREATE TABLE forms (
  application_id INTEGER PRIMARY KEY REFERENCES applications (id) ON DELETE CASCADE,
  fields         TEXT NOT NULL -- JSON
);
