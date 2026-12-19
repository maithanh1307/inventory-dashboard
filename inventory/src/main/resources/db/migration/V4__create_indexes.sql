
CREATE INDEX idx_vehicle_dealership_status_stockin
    ON vehicle (dealership_id, status, stock_in_date);


CREATE INDEX idx_vehicle_dealership_make_model
    ON vehicle (dealership_id, make, model);


CREATE INDEX idx_aging_action_vehicle_created
    ON aging_action (vehicle_id, created_at DESC, id DESC);
