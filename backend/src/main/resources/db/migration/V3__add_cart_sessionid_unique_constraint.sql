-- Add unique constraint to cart.session_id to prevent duplicate guest carts
-- In PostgreSQL, NULL values don't violate unique constraints, so guest and user carts can coexist

-- First, handle any existing duplicate session_ids (if any)
DELETE FROM public.cart 
WHERE id NOT IN (
    SELECT MAX(id) FROM public.cart 
    WHERE session_id IS NOT NULL 
    GROUP BY session_id
) AND session_id IS NOT NULL;

-- Delete any duplicate user_id entries (keep latest)
DELETE FROM public.cart 
WHERE id NOT IN (
    SELECT MAX(id) FROM public.cart 
    WHERE user_id IS NOT NULL 
    GROUP BY user_id
) AND user_id IS NOT NULL;

-- Add unique constraint on session_id
ALTER TABLE public.cart 
ADD CONSTRAINT uk_cart_session_id UNIQUE (session_id);

-- Ensure user_id constraint is named properly
ALTER TABLE public.cart 
DROP CONSTRAINT IF EXISTS cart_user_id_key;

ALTER TABLE public.cart 
ADD CONSTRAINT uk_cart_user_id UNIQUE (user_id);
