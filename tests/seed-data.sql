-- Sample data for local testing
INSERT INTO customers (id, name, email)
VALUES ('a1b2c3d4-e5f6-7890-abcd-ef1234567890', 'Jane Doe', 'jane.doe@example.com');

INSERT INTO products (id, name, price, currency) VALUES
  ('11111111-1111-1111-1111-111111111111', 'Laptop', 999.99, 'USD'),
  ('22222222-2222-2222-2222-222222222222', 'Mouse', 29.99, 'USD'),
  ('33333333-3333-3333-3333-333333333333', 'Keyboard', 79.99, 'USD');

INSERT INTO warehouses (id, name, latitude, longitude) VALUES
  ('aaaa1111-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'NYC Warehouse', 40.7128, -74.0060),
  ('bbbb2222-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'LA Warehouse', 34.0522, -118.2437);

INSERT INTO inventory (id, warehouse_id, product_id, quantity, version) VALUES
  ('10000000-0000-0000-0000-000000000001', 'aaaa1111-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '11111111-1111-1111-1111-111111111111', 10, 0),
  ('10000000-0000-0000-0000-000000000002', 'aaaa1111-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '22222222-2222-2222-2222-222222222222', 50, 0),
  ('10000000-0000-0000-0000-000000000003', 'aaaa1111-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '33333333-3333-3333-3333-333333333333', 25, 0),
  ('10000000-0000-0000-0000-000000000004', 'bbbb2222-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '11111111-1111-1111-1111-111111111111', 7, 0),
  ('10000000-0000-0000-0000-000000000005', 'bbbb2222-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '22222222-2222-2222-2222-222222222222', 100, 0),
  ('10000000-0000-0000-0000-000000000006', 'bbbb2222-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '33333333-3333-3333-3333-333333333333', 15, 0);
