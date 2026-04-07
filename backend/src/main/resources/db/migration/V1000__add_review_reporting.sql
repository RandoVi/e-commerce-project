ALTER TABLE public.reviews
    ADD COLUMN IF NOT EXISTS report_count INTEGER NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_reviews_report_count ON public.reviews (report_count);
