-- ============================================================
-- Database Migration Script for Admin Tier System
-- ============================================================
-- This script adds the necessary schema for the admin tier system.
-- Run this on your database before deploying the updated application.
-- ============================================================

-- Table: admin_audit_logs
-- Tracks all admin-related actions for audit trail
CREATE TABLE IF NOT EXISTS admin_audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    performed_by_user_id BIGINT NOT NULL,
    performed_by_email VARCHAR(255) NOT NULL,
    target_user_id BIGINT NOT NULL,
    target_user_email VARCHAR(255) NOT NULL,
    action VARCHAR(50) NOT NULL COMMENT 'Action type: PROMOTED_TO_ADMIN, DEMOTED_FROM_ADMIN, ADMIN_2FA_SETUP, etc.',
    details VARCHAR(500),
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ip_address VARCHAR(45) NOT NULL,
    KEY idx_target_user (target_user_id),
    KEY idx_performed_by (performed_by_user_id),
    KEY idx_timestamp (timestamp),
    KEY idx_action (action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Audit log for admin tier system - tracks promotions, demotions, and setup activities';

-- Modify: users table
-- Add admin tier and setup tracking columns
ALTER TABLE users 
ADD COLUMN IF NOT EXISTS admin_tier VARCHAR(20) 
    DEFAULT 'USER' 
    COMMENT 'Admin tier: SUPER_ADMIN, ADMIN, or USER' 
    AFTER roles;

ALTER TABLE users 
ADD COLUMN IF NOT EXISTS requires_admin_setup BOOLEAN 
    DEFAULT FALSE 
    COMMENT 'Flag indicating if admin needs to complete initial setup (password + 2FA)' 
    AFTER admin_tier;

ALTER TABLE users 
ADD COLUMN IF NOT EXISTS promoted_at TIMESTAMP NULL 
    COMMENT 'When this user was promoted to admin' 
    AFTER requires_admin_setup;

ALTER TABLE users 
ADD COLUMN IF NOT EXISTS promoted_by_user_id BIGINT NULL 
    COMMENT 'ID of the admin who promoted this user' 
    AFTER promoted_at;

ALTER TABLE users 
ADD COLUMN IF NOT EXISTS temp_password VARCHAR(255) NULL 
    COMMENT 'Encoded temporary password for initial admin setup (becomes null after permanent password is set)' 
    AFTER promoted_by_user_id;

ALTER TABLE users 
ADD COLUMN IF NOT EXISTS temp_password_expires_at TIMESTAMP NULL 
    COMMENT 'Expiration time for temporary password (24-48 hours)' 
    AFTER temp_password;

-- Add indexes for admin tier system
ALTER TABLE users ADD KEY IF NOT EXISTS idx_admin_tier (admin_tier);
ALTER TABLE users ADD KEY IF NOT EXISTS idx_requires_admin_setup (requires_admin_setup);
ALTER TABLE users ADD KEY IF NOT EXISTS idx_promoted_by (promoted_by_user_id);

-- ============================================================
-- Data Migration (Optional - modify existing admins)
-- ============================================================
-- Uncomment and customize if you need to migrate existing admin users:

-- Example: Set existing admins to ADMIN tier (assuming 'ADMIN' is in roles)
-- UPDATE users 
-- SET admin_tier = 'ADMIN' 
-- WHERE roles LIKE '%ADMIN%' AND admin_tier = 'USER';

-- Example: Set first created admin to SUPER_ADMIN
-- For the FIRST admin user by creation date:
-- UPDATE users 
-- SET admin_tier = 'SUPER_ADMIN' 
-- WHERE roles LIKE '%ADMIN%' AND admin_tier = 'USER'
-- ORDER BY created_at ASC 
-- LIMIT 1;

-- ============================================================
-- Verification Queries
-- ============================================================
-- Run these to verify the migration completed successfully:

-- Check new columns exist:
-- DESCRIBE users;

-- View admin tier statistics:
-- SELECT admin_tier, COUNT(*) as count FROM users GROUP BY admin_tier;

-- Check super admin exists:
-- SELECT id, email, admin_tier FROM users WHERE admin_tier = 'SUPER_ADMIN';

-- View recent audit logs:
-- SELECT * FROM admin_audit_logs ORDER BY timestamp DESC LIMIT 10;

-- ============================================================
-- Rollback Script (If Needed)
-- ============================================================
-- To revert these changes (not recommended in production):

-- ALTER TABLE users DROP COLUMN IF EXISTS admin_tier;
-- ALTER TABLE users DROP COLUMN IF EXISTS requires_admin_setup;
-- ALTER TABLE users DROP COLUMN IF EXISTS promoted_at;
-- ALTER TABLE users DROP COLUMN IF EXISTS promoted_by_user_id;
-- ALTER TABLE users DROP COLUMN IF EXISTS temp_password;
-- ALTER TABLE users DROP COLUMN IF EXISTS temp_password_expires_at;
-- DROP TABLE IF EXISTS admin_audit_logs;

-- ============================================================
-- Notes
-- ============================================================
-- 1. This migration is backward compatible - new columns have defaults
-- 2. Existing users will default to admin_tier = 'USER'
-- 3. The SuperAdminInitializer will create the first super admin on startup
-- 4. No data loss occurs - this is a pure schema extension
-- 5. For production: test migration on backup first
-- 6. Backup your database before running this migration
