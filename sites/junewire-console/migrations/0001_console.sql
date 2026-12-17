CREATE TABLE campaigns (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  goal TEXT NOT NULL DEFAULT '',
  destination TEXT NOT NULL DEFAULT '',
  launch_on TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE posts (
  id TEXT PRIMARY KEY,
  campaign_id TEXT NOT NULL REFERENCES campaigns(id),
  title TEXT NOT NULL,
  channel TEXT NOT NULL,
  stage TEXT NOT NULL CHECK (stage IN ('Draft', 'Ready', 'Scheduled', 'Published')),
  publish_on TEXT NOT NULL DEFAULT '',
  caption TEXT NOT NULL DEFAULT '',
  live_url TEXT NOT NULL DEFAULT '',
  views INTEGER CHECK (views >= 0),
  clicks INTEGER CHECK (clicks >= 0),
  metrics_on TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX posts_campaign ON posts(campaign_id, publish_on);
CREATE INDEX posts_schedule ON posts(publish_on, stage);

CREATE TABLE media (
  id TEXT PRIMARY KEY,
  fingerprint TEXT NOT NULL UNIQUE,
  name TEXT NOT NULL,
  mime TEXT NOT NULL,
  bytes INTEGER NOT NULL CHECK (bytes > 0),
  state TEXT NOT NULL CHECK (state IN ('uploading', 'completing', 'ready', 'deleting')),
  upload_id TEXT,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE upload_parts (
  media_id TEXT NOT NULL REFERENCES media(id) ON DELETE CASCADE,
  part_number INTEGER NOT NULL,
  etag TEXT NOT NULL,
  PRIMARY KEY (media_id, part_number)
);

CREATE TABLE post_media (
  post_id TEXT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
  media_id TEXT NOT NULL REFERENCES media(id),
  PRIMARY KEY (post_id, media_id)
);
CREATE INDEX post_media_asset ON post_media(media_id);

CREATE TABLE reports (
  id TEXT PRIMARY KEY,
  submitted_at TEXT NOT NULL,
  category TEXT NOT NULL,
  message TEXT NOT NULL,
  build TEXT NOT NULL DEFAULT '',
  device TEXT NOT NULL DEFAULT '',
  location TEXT NOT NULL DEFAULT '',
  quest TEXT NOT NULL DEFAULT '',
  severity TEXT NOT NULL DEFAULT 'Normal' CHECK (severity IN ('Normal', 'High', 'Blocker')),
  stage TEXT NOT NULL DEFAULT 'New' CHECK (stage IN ('New', 'Triaged', 'Ready to retest', 'Verified')),
  issue_url TEXT NOT NULL DEFAULT '',
  retest_build TEXT NOT NULL DEFAULT '',
  notes TEXT NOT NULL DEFAULT ''
);
CREATE INDEX reports_queue ON reports(stage, severity, submitted_at DESC);

CREATE TABLE builds (
  id TEXT PRIMARY KEY,
  version TEXT NOT NULL UNIQUE,
  track TEXT NOT NULL,
  stage TEXT NOT NULL CHECK (stage IN ('Candidate', 'Active', 'Superseded')),
  notes TEXT NOT NULL DEFAULT '',
  play_url TEXT NOT NULL DEFAULT '',
  updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

