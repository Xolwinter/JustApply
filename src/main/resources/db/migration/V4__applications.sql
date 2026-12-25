CREATE TABLE applications (
  id       INTEGER PRIMARY KEY,
  company  TEXT NOT NULL,
  role     TEXT NOT NULL,
  country  TEXT NOT NULL,
  language TEXT NOT NULL,
  ad       TEXT NOT NULL,
  analysis TEXT, -- JSON, null until the ad has been compared
  created  TEXT NOT NULL DEFAULT (date('now'))
);
