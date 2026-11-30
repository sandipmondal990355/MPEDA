-- Logistics service schema (gen_random_uuid() is built in since PostgreSQL 13)

CREATE SEQUENCE shipment_no_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE shipments (
    id                   UUID                     NOT NULL DEFAULT gen_random_uuid(),
    shipment_no          VARCHAR(80)              NOT NULL,
    source_location_id   UUID                     NOT NULL,
    destination_plant_id UUID                     NOT NULL,
    planned_at           TIMESTAMP WITH TIME ZONE,
    dispatched_at        TIMESTAMP WITH TIME ZONE,
    arrived_at           TIMESTAMP WITH TIME ZONE,
    status               VARCHAR(30)              NOT NULL DEFAULT 'CREATED',
    created_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_shipments PRIMARY KEY (id),
    CONSTRAINT ux_shipments_shipment_no UNIQUE (shipment_no),
    CONSTRAINT ck_shipments_status CHECK (status IN ('CREATED','DISPATCHED','IN_TRANSIT','ARRIVED','RECEIVED','CANCELLED'))
);
CREATE INDEX ix_shipments_source_location_id   ON shipments (source_location_id);
CREATE INDEX ix_shipments_destination_plant_id ON shipments (destination_plant_id);
CREATE INDEX ix_shipments_planned_at           ON shipments (planned_at);
CREATE INDEX ix_shipments_status               ON shipments (status);

CREATE TABLE shipment_vehicles (
    id            UUID                     NOT NULL DEFAULT gen_random_uuid(),
    shipment_id   UUID                     NOT NULL,
    vehicle_id    UUID                     NOT NULL,
    driver_name   VARCHAR(200),
    driver_mobile VARCHAR(20),
    assigned_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_shipment_vehicles PRIMARY KEY (id),
    CONSTRAINT fk_shipment_vehicles_shipment FOREIGN KEY (shipment_id) REFERENCES shipments (id)
);
CREATE INDEX ix_shipment_vehicles_shipment_id ON shipment_vehicles (shipment_id);
CREATE INDEX ix_shipment_vehicles_vehicle_id  ON shipment_vehicles (vehicle_id);

CREATE TABLE shipment_items (
    id          UUID           NOT NULL DEFAULT gen_random_uuid(),
    shipment_id UUID           NOT NULL,
    lot_id      UUID           NOT NULL,
    quantity    NUMERIC(14,3)  NOT NULL,
    unit        VARCHAR(20)    NOT NULL DEFAULT 'KG',
    CONSTRAINT pk_shipment_items PRIMARY KEY (id),
    CONSTRAINT fk_shipment_items_shipment FOREIGN KEY (shipment_id) REFERENCES shipments (id),
    CONSTRAINT ck_shipment_items_quantity CHECK (quantity > 0),
    -- a lot can appear only once per shipment (backs the 409 on "add item")
    CONSTRAINT ux_shipment_items_shipment_lot UNIQUE (shipment_id, lot_id)
);
CREATE INDEX ix_shipment_items_shipment_id ON shipment_items (shipment_id);
CREATE INDEX ix_shipment_items_lot_id      ON shipment_items (lot_id);

CREATE TABLE plant_receipts (
    id                UUID           NOT NULL DEFAULT gen_random_uuid(),
    shipment_id       UUID           NOT NULL,
    received_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    received_quantity NUMERIC(14,3)  NOT NULL,
    unit              VARCHAR(20)    NOT NULL DEFAULT 'KG',
    remarks           VARCHAR(1000),
    status            VARCHAR(20)    NOT NULL DEFAULT 'RECEIVED',
    CONSTRAINT pk_plant_receipts PRIMARY KEY (id),
    CONSTRAINT fk_plant_receipts_shipment FOREIGN KEY (shipment_id) REFERENCES shipments (id),
    CONSTRAINT ux_plant_receipts_shipment UNIQUE (shipment_id),
    CONSTRAINT ck_plant_receipts_qty CHECK (received_quantity >= 0)
);
CREATE INDEX ix_plant_receipts_received_at ON plant_receipts (received_at);
CREATE INDEX ix_plant_receipts_status      ON plant_receipts (status);

CREATE TABLE plant_receipt_items (
    id                UUID          NOT NULL DEFAULT gen_random_uuid(),
    receipt_id        UUID          NOT NULL,
    lot_id            UUID          NOT NULL,
    received_quantity NUMERIC(14,3) NOT NULL,
    CONSTRAINT pk_plant_receipt_items PRIMARY KEY (id),
    CONSTRAINT fk_plant_receipt_items_receipt FOREIGN KEY (receipt_id) REFERENCES plant_receipts (id),
    CONSTRAINT ck_plant_receipt_items_qty CHECK (received_quantity >= 0)
);
CREATE INDEX ix_plant_receipt_items_receipt_id ON plant_receipt_items (receipt_id);
CREATE INDEX ix_plant_receipt_items_lot_id     ON plant_receipt_items (lot_id);

CREATE TABLE logistics_events (
    id           UUID                     NOT NULL DEFAULT gen_random_uuid(),
    shipment_id  UUID                     NOT NULL,
    event_type   VARCHAR(50)              NOT NULL,
    event_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    latitude     NUMERIC(10,7),
    longitude    NUMERIC(10,7),
    payload_json JSONB,
    CONSTRAINT pk_logistics_events PRIMARY KEY (id),
    CONSTRAINT fk_logistics_events_shipment FOREIGN KEY (shipment_id) REFERENCES shipments (id)
);
CREATE INDEX ix_logistics_events_shipment_id ON logistics_events (shipment_id);
CREATE INDEX ix_logistics_events_event_type  ON logistics_events (event_type);
CREATE INDEX ix_logistics_events_event_at    ON logistics_events (event_at);
