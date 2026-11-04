-- Ensure any existing null values are backfilled before enforcing NOT NULL
UPDATE earning_rule SET valid_from = CURRENT_DATE WHERE valid_from IS NULL;
UPDATE earning_rule SET valid_to = CURRENT_DATE WHERE valid_to IS NULL;

-- Enforce NOT NULL on valid_from and valid_to
ALTER TABLE earning_rule ALTER COLUMN valid_from SET NOT NULL;
ALTER TABLE earning_rule ALTER COLUMN valid_to SET NOT NULL;

-- Add check constraint to ensure amount_per_point > 0
ALTER TABLE earning_rule ADD CONSTRAINT chk_earning_rule__amount_per_point CHECK (amount_per_point > 0);
