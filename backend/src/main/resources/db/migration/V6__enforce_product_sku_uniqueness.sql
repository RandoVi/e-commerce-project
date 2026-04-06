-- Enforce SKU integrity at DB level to back admin CRUD and bulk upload flows.

-- 1) Backfill null/blank SKUs defensively for legacy rows.
UPDATE public.product
SET sku = 'SEED-' || id
WHERE sku IS NULL OR btrim(sku) = '';

-- 2) Abort migration if case-insensitive duplicates still exist.
DO $$
DECLARE
    duplicate_skus text;
BEGIN
    SELECT string_agg(dup.normalized_sku, ', ' ORDER BY dup.normalized_sku)
    INTO duplicate_skus
    FROM (
        SELECT lower(btrim(sku)) AS normalized_sku
        FROM public.product
        GROUP BY lower(btrim(sku))
        HAVING COUNT(*) > 1
    ) dup;

    IF duplicate_skus IS NOT NULL THEN
        RAISE EXCEPTION
            'Cannot enforce SKU uniqueness. Duplicate SKUs (case-insensitive): %',
            duplicate_skus;
    END IF;
END $$;

-- 3) Normalize whitespace-only edge cases and enforce constraints.
UPDATE public.product
SET sku = btrim(sku)
WHERE sku <> btrim(sku);

ALTER TABLE public.product
    ALTER COLUMN sku SET NOT NULL;

ALTER TABLE public.product
    ADD CONSTRAINT chk_product_sku_not_blank CHECK (btrim(sku) <> '');

-- 4) Enforce case-insensitive uniqueness in line with findBySkuIgnoreCase().
CREATE UNIQUE INDEX idx_product_sku_unique_ci
    ON public.product (lower(sku));