-- Captain / master name captured at trip start (snapshot), so reads need no call to Identity-Service.
ALTER TABLE trips ADD COLUMN IF NOT EXISTS captain_name VARCHAR(150);
