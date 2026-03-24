-- Add missing indexes for high-traffic read endpoints
-- These indexes optimize queries on frequently accessed lookup tables

-- Product Brand optimizations
CREATE INDEX idx_product_brand_id ON product_brand(id);

-- Product Category optimizations (already has slug UNIQUE, but add id for joins)
CREATE INDEX idx_product_category_id ON product_category(id);

-- Product Type optimizations
CREATE INDEX idx_product_type_id ON product_type(id);

-- Cart Item optimizations for foreign key lookups and cart retrieval
CREATE INDEX idx_cart_item_cart_id ON cart_item(cart_id);
CREATE INDEX idx_cart_item_product_id ON cart_item(product_id);

-- Order status optimization
CREATE INDEX idx_order_status ON "order"(status);

-- Product rating optimization
CREATE INDEX idx_product_rating ON product(rating);
