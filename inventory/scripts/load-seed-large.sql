-- Adds 50,000 synthetic vehicles to the dealership "Downtown Motors" for the performance check.
-- All VINs start with PRF so they can be removed again (see load-seed-large.sh clean).
SET SESSION cte_max_recursion_depth = 100000;

INSERT INTO vehicle (dealership_id, vin, make, model, model_year, trim_level, colour, price, stock_in_date, status)
WITH RECURSIVE seq (n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 50000
)
SELECT (SELECT id FROM dealership WHERE name = 'Downtown Motors'),
       CONCAT('PRF', LPAD(n, 14, '0')),
       ELT(1 + MOD(n, 6), 'Toyota', 'Honda', 'Ford', 'BMW', 'Hyundai', 'Kia'),
       ELT(1 + MOD(n, 4), 'Alpha', 'Beta', 'Gamma', 'Delta'),
       2020 + MOD(n, 6),
       NULL,
       ELT(1 + MOD(n, 5), 'White', 'Black', 'Silver', 'Blue', 'Red'),
       15000 + MOD(n * 37, 40000),
       DATE_SUB(CURDATE(), INTERVAL MOD(n * 7, 500) DAY),
       IF(MOD(n, 20) = 0, 'SOLD', 'IN_STOCK')
FROM seq;

-- An action on one in ten of the aging vehicles, so the "current action" query has real work to do.
INSERT INTO aging_action (vehicle_id, action_type, note, logged_by)
SELECT v.id, 'UNDER_REVIEW', 'load test', 'perf-seed'
FROM vehicle v
WHERE v.vin LIKE 'PRF%'
  AND MOD(v.id, 10) = 0
  AND v.stock_in_date < DATE_SUB(CURDATE(), INTERVAL 90 DAY);
