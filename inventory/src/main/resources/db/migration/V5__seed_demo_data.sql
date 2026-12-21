

INSERT INTO dealership (name, timezone) VALUES
    ('Downtown Motors', 'Europe/London'),
    ('Riverside Auto', 'America/New_York');

SET @d1 = (SELECT id FROM dealership WHERE name = 'Downtown Motors');
SET @d2 = (SELECT id FROM dealership WHERE name = 'Riverside Auto');

INSERT INTO vehicle (dealership_id, vin, make, model, model_year, trim_level, colour, price, stock_in_date, status) VALUES
    (@d1, '1KL1DT00000000001', 'Toyota', 'Corolla', 2025, 'SE', 'White', 24500.00, DATE_SUB(CURDATE(), INTERVAL 0 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000002', 'Honda', 'Civic', 2025, 'Sport', 'Blue', 26800.00, DATE_SUB(CURDATE(), INTERVAL 15 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000003', 'Ford', 'Focus', 2024, 'Titanium', 'Grey', 21900.00, DATE_SUB(CURDATE(), INTERVAL 45 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000004', 'Toyota', 'Camry', 2024, 'LE', 'Silver', 29900.00, DATE_SUB(CURDATE(), INTERVAL 89 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000005', 'Honda', 'Accord', 2024, 'EX', 'Black', 31500.00, DATE_SUB(CURDATE(), INTERVAL 90 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000006', 'Ford', 'Mustang', 2023, 'GT', 'Red', 42900.00, DATE_SUB(CURDATE(), INTERVAL 91 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000007', 'BMW', '3 Series', 2023, '330i', 'Black', 44800.00, DATE_SUB(CURDATE(), INTERVAL 120 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000008', 'Toyota', 'RAV4', 2023, 'XLE', 'Green', 33700.00, DATE_SUB(CURDATE(), INTERVAL 180 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000009', 'Honda', 'CR-V', 2022, 'LX', 'Silver', 27900.00, DATE_SUB(CURDATE(), INTERVAL 400 DAY), 'IN_STOCK'),
    (@d1, '1KL1DT00000000010', 'Ford', 'Explorer', 2024, 'XLT', 'Blue', 38900.00, DATE_SUB(CURDATE(), INTERVAL 100 DAY), 'RESERVED'),
    (@d1, '1KL1DT00000000011', 'Toyota', 'Prius', 2025, 'LE', 'White', 28900.00, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'IN_TRANSIT'),
    (@d1, '1KL1DT00000000012', 'Honda', 'Civic', 2023, 'LX', 'Grey', 20500.00, DATE_SUB(CURDATE(), INTERVAL 200 DAY), 'SOLD');

INSERT INTO vehicle (dealership_id, vin, make, model, model_year, trim_level, colour, price, stock_in_date, status) VALUES
    (@d2, '1KL2DT00000000001', 'Hyundai', 'Tucson', 2025, 'SEL', 'Grey', 32100.00, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000002', 'Kia', 'Sportage', 2025, 'EX', 'Red', 31400.00, DATE_SUB(CURDATE(), INTERVAL 30 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000003', 'Mazda', 'CX-5', 2024, 'Touring', 'Blue', 30900.00, DATE_SUB(CURDATE(), INTERVAL 60 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000004', 'Hyundai', 'Elantra', 2024, 'SEL', 'Silver', 23400.00, DATE_SUB(CURDATE(), INTERVAL 95 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000005', 'Kia', 'Sorento', 2023, 'LX', 'Black', 34700.00, DATE_SUB(CURDATE(), INTERVAL 130 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000006', 'Mazda', '3', 2022, 'Select', 'White', 22800.00, DATE_SUB(CURDATE(), INTERVAL 250 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000007', 'Hyundai', 'Santa Fe', 2022, 'SE', 'Brown', 31900.00, DATE_SUB(CURDATE(), INTERVAL 365 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000008', 'Toyota', 'Corolla', 2024, 'LE', 'Grey', 22900.00, DATE_SUB(CURDATE(), INTERVAL 91 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000009', 'Ford', 'Focus', 2023, 'SE', 'Orange', 19900.00, DATE_SUB(CURDATE(), INTERVAL 150 DAY), 'IN_STOCK'),
    (@d2, '1KL2DT00000000010', 'BMW', 'X3', 2025, 'xDrive30i', 'Black', 52800.00, DATE_SUB(CURDATE(), INTERVAL 12 DAY), 'IN_STOCK');

INSERT INTO aging_action (vehicle_id, action_type, note, logged_by, created_at) VALUES
    ((SELECT id FROM vehicle WHERE vin = '1KL1DT00000000009'), 'UNDER_REVIEW', 'Flagged at monthly stock meeting', 'seed-manager', DATE_SUB(NOW(6), INTERVAL 20 DAY)),
    ((SELECT id FROM vehicle WHERE vin = '1KL1DT00000000009'), 'PRICE_REDUCTION_PLANNED', 'Reduce price by 8% next week', 'seed-manager', DATE_SUB(NOW(6), INTERVAL 3 DAY)),
    ((SELECT id FROM vehicle WHERE vin = '1KL1DT00000000007'), 'PROMOTION_PLANNED', 'Include in spring finance offer', 'seed-manager', DATE_SUB(NOW(6), INTERVAL 10 DAY)),
    ((SELECT id FROM vehicle WHERE vin = '1KL1DT00000000008'), 'WHOLESALE_AUCTION_PLANNED', 'Send to auction if unsold by month end', 'seed-manager', DATE_SUB(NOW(6), INTERVAL 5 DAY)),
    ((SELECT id FROM vehicle WHERE vin = '1KL2DT00000000007'), 'PRICE_REDUCED', 'Price cut by 10% on the 1st', 'seed-manager', DATE_SUB(NOW(6), INTERVAL 7 DAY));
