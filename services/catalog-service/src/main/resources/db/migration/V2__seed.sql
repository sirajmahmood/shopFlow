-- ShopFlow catalog-service: sample seed data for local/dev environments

INSERT INTO categories (name, slug) VALUES
    ('Electronics', 'electronics'),
    ('Home & Kitchen', 'home-kitchen'),
    ('Sportswear', 'sportswear'),
    ('Books', 'books');

INSERT INTO products (sku, name, description, price, currency, category_id, image_url, stock_quantity, active) VALUES
    ('ELEC-0001', 'Wireless Noise-Cancelling Headphones', 'Over-ear Bluetooth headphones with active noise cancellation and 30h battery life.', 199.99, 'USD',
        (SELECT id FROM categories WHERE slug = 'electronics'), NULL, 150, TRUE),
    ('ELEC-0002', '4K Streaming Media Player', 'Compact media streaming device with 4K HDR support and voice remote.', 49.99, 'USD',
        (SELECT id FROM categories WHERE slug = 'electronics'), NULL, 300, TRUE),
    ('HOME-0001', 'Stainless Steel French Press', '34oz double-wall insulated French press coffee maker.', 34.50, 'USD',
        (SELECT id FROM categories WHERE slug = 'home-kitchen'), NULL, 80, TRUE),
    ('HOME-0002', 'Non-Stick Cookware Set (10-Piece)', 'Durable non-stick cookware set including pots, pans, and lids.', 129.00, 'USD',
        (SELECT id FROM categories WHERE slug = 'home-kitchen'), NULL, 45, TRUE),
    ('SPRT-0001', 'Men''s Running Shoes', 'Lightweight breathable running shoes with cushioned sole.', 74.95, 'USD',
        (SELECT id FROM categories WHERE slug = 'sportswear'), NULL, 200, TRUE),
    ('SPRT-0002', 'Yoga Mat Premium', 'Extra-thick non-slip yoga mat with carrying strap.', 29.99, 'USD',
        (SELECT id FROM categories WHERE slug = 'sportswear'), NULL, 500, TRUE),
    ('BOOK-0001', 'The Pragmatic Programmer', '20th anniversary edition, software craftsmanship classic.', 39.99, 'USD',
        (SELECT id FROM categories WHERE slug = 'books'), NULL, 120, TRUE),
    ('BOOK-0002', 'Clean Architecture', 'A craftsman''s guide to software structure and design.', 42.50, 'USD',
        (SELECT id FROM categories WHERE slug = 'books'), NULL, 0, FALSE);
