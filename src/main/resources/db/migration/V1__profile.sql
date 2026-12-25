CREATE TABLE profile (
  id           INTEGER PRIMARY KEY CHECK (id = 1),
  name         TEXT NOT NULL,
  email        TEXT NOT NULL,
  phone        TEXT NOT NULL,
  city         TEXT NOT NULL,
  links        TEXT NOT NULL,
  languages_fr TEXT NOT NULL,
  languages_en TEXT NOT NULL,
  hide         TEXT NOT NULL
);
