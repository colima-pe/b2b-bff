-- Country of the site that serves each store
ALTER TABLE store ADD COLUMN country_code VARCHAR(2) NOT NULL DEFAULT 'PE'
    CHECK (country_code IN ('PE', 'CO', 'AR', 'MX'));
