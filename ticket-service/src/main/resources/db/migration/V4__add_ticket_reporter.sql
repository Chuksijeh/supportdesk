ALTER TABLE tickets ADD COLUMN reporter_id UUID;

-- tickets created before authentication existed belong to nobody; only staff can see them
UPDATE tickets SET reporter_id = '00000000-0000-0000-0000-000000000000';

ALTER TABLE tickets ALTER COLUMN reporter_id SET NOT NULL;

CREATE INDEX idx_tickets_reporter_created_at ON tickets (reporter_id, created_at DESC);