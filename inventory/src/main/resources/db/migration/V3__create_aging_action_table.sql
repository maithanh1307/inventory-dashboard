
CREATE TABLE aging_action (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    vehicle_id  BIGINT       NOT NULL,
    action_type VARCHAR(40)  NOT NULL,
    note        VARCHAR(500) NULL,
    logged_by   VARCHAR(100) NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_aging_action_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicle (id),
    CONSTRAINT chk_aging_action_type CHECK (action_type IN (
        'PRICE_REDUCTION_PLANNED', 'PRICE_REDUCED', 'PROMOTION_PLANNED',
        'TRANSFER_TO_OTHER_DEALER', 'WHOLESALE_AUCTION_PLANNED',
        'UNDER_REVIEW', 'NO_ACTION_REQUIRED'))
) ENGINE = InnoDB;
