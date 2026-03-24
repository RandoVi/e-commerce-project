-- Seed reviews for testing
INSERT INTO public.reviews (product_id, user_id, rating, comment, status, moderation_notes, anonymous, verified_purchase, helpful_votes, unhelpful_votes, created_at, updated_at)
VALUES
  (1, 1, 5, 'Great product!', 'APPROVED', NULL, false, true, 10, 0, NOW(), NOW()),
  (1, 2, 4, 'Good value for money.', 'APPROVED', NULL, false, true, 5, 1, NOW(), NOW()),
  (2, 1, 3, 'Average quality.', 'PENDING', NULL, false, false, 2, 3, NOW(), NOW()),
  (2, 3, 2, 'Not satisfied.', 'REJECTED', 'Spam', false, false, 0, 5, NOW(), NOW()),
  (3, 2, 5, 'Excellent! Highly recommend.', 'APPROVED', NULL, false, true, 8, 0, NOW(), NOW());
