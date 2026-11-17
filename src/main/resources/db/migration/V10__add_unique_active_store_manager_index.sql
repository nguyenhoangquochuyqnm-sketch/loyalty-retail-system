-- =============================================================================
-- V10__add_unique_active_store_manager_index.sql
-- Enforce at most one ACTIVE STORE_MANAGER per store (API spec 7.3 & Appendix B)
-- =============================================================================

CREATE UNIQUE INDEX IF NOT EXISTS ux_user_account__active_store_manager
    ON user_account (store_id)
    WHERE role = 'STORE_MANAGER' AND status = 'ACTIVE' AND store_id IS NOT NULL;
