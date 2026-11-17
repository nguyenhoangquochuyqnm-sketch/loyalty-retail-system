-- =============================================================================
-- V12__seed_system_config.sql
-- Seed baseline runtime system configuration keys (API spec Section 13.2)
-- =============================================================================

INSERT INTO system_config (id, config_key, config_value, updated_at, updated_by_id)
VALUES
    (
        nextval('sequence_generator'),
        'voucher.lockTtlMinutes',
        '15',
        CURRENT_TIMESTAMP,
        (SELECT id FROM user_account WHERE role = 'ADMIN' ORDER BY id ASC LIMIT 1)
    ),
    (
        nextval('sequence_generator'),
        'points.expiryMonths',
        '12',
        CURRENT_TIMESTAMP,
        (SELECT id FROM user_account WHERE role = 'ADMIN' ORDER BY id ASC LIMIT 1)
    ),
    (
        nextval('sequence_generator'),
        'invoice.draftTtlMinutes',
        '120',
        CURRENT_TIMESTAMP,
        (SELECT id FROM user_account WHERE role = 'ADMIN' ORDER BY id ASC LIMIT 1)
    ),
    (
        nextval('sequence_generator'),
        'report.maxRangeDays',
        '365',
        CURRENT_TIMESTAMP,
        (SELECT id FROM user_account WHERE role = 'ADMIN' ORDER BY id ASC LIMIT 1)
    )
ON CONFLICT (config_key) DO NOTHING;
