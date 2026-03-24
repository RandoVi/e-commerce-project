-- ============================================================
-- Migration: Add Email Hash Columns for O(1) User Lookups
-- ============================================================
-- This migration adds deterministic SHA-256 hash columns for efficient
-- email-based user lookups without expensive full-table encryption scans.
-- ============================================================

-- Add email_hash column to users table
ALTER TABLE public.users 
ADD COLUMN IF NOT EXISTS email_hash VARCHAR(64) UNIQUE;

-- Add oauth_provider_id_hash column to users table  
ALTER TABLE public.users 
ADD COLUMN IF NOT EXISTS oauth_provider_id_hash VARCHAR(64);

-- Create indexes for fast lookups
CREATE INDEX IF NOT EXISTS idx_email_hash ON public.users(email_hash);
CREATE INDEX IF NOT EXISTS idx_oauth_provider_id_hash ON public.users(oauth_provider_id_hash);

-- Add first_name and last_name columns (encrypted fields)
ALTER TABLE public.users 
ADD COLUMN IF NOT EXISTS first_name VARCHAR(255);

ALTER TABLE public.users 
ADD COLUMN IF NOT EXISTS last_name VARCHAR(255);

-- Create indexes for encrypted name fields
CREATE INDEX IF NOT EXISTS idx_first_name ON public.users(first_name);
CREATE INDEX IF NOT EXISTS idx_last_name ON public.users(last_name);
