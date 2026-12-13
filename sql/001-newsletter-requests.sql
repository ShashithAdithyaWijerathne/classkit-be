-- Apply using the existing DBA/migration process before deploying with ddl-auto=validate.
-- No automatic production schema mutation is performed by the application.
CREATE TABLE IF NOT EXISTS newsletter_requests (
  email VARCHAR(160) NOT NULL PRIMARY KEY,
  requested_at DATETIME(6) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
);
