-- V1__init_procurement_schema.sql
-- MPEDA Seafood Traceability - Procurement Service Schema

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Procurements Table
CREATE TABLE IF NOT EXISTS procurements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    procurement_no VARCHAR(80) NOT NULL UNIQUE,
    seller_id UUID NOT NULL,
    buyer_id UUID NOT NULL,
    procurement_date TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'RESERVED', 'CONFIRMED', 'CANCELLED', 'CLOSED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_procurements_seller_id ON procurements(seller_id);
CREATE INDEX IF NOT EXISTS idx_procurements_buyer_id ON procurements(buyer_id);
CREATE INDEX IF NOT EXISTS idx_procurements_procurement_date ON procurements(procurement_date);
CREATE INDEX IF NOT EXISTS idx_procurements_status ON procurements(status);

-- 2. Procurement Items Table
CREATE TABLE IF NOT EXISTS procurement_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    procurement_id UUID NOT NULL REFERENCES procurements(id) ON DELETE CASCADE,
    lot_id UUID NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit VARCHAR(20) NOT NULL DEFAULT 'KG'
);

CREATE INDEX IF NOT EXISTS idx_procurement_items_procurement_id ON procurement_items(procurement_id);
CREATE INDEX IF NOT EXISTS idx_procurement_items_lot_id ON procurement_items(lot_id);

-- 3. Allocations Table
CREATE TABLE IF NOT EXISTS allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_lot_id UUID NOT NULL,
    buyer_id UUID NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit VARCHAR(20) NOT NULL DEFAULT 'KG',
    status VARCHAR(20) NOT NULL DEFAULT 'RESERVED' CHECK (status IN ('RESERVED', 'CONFIRMED', 'RELEASED')),
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_allocations_source_lot_id ON allocations(source_lot_id);
CREATE INDEX IF NOT EXISTS idx_allocations_buyer_id ON allocations(buyer_id);
CREATE INDEX IF NOT EXISTS idx_allocations_status ON allocations(status);

-- 4. Quantity Balances Table
CREATE TABLE IF NOT EXISTS quantity_balances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_lot_id UUID NOT NULL UNIQUE,
    total_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (total_quantity >= 0),
    reserved_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (reserved_quantity >= 0),
    allocated_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (allocated_quantity >= 0),
    available_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (available_quantity >= 0),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_quantity_balances_available ON quantity_balances(available_quantity);

-- 5. Quantity Ledger Table
CREATE TABLE IF NOT EXISTS quantity_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_lot_id UUID NOT NULL,
    allocation_id UUID REFERENCES allocations(id) ON DELETE SET NULL,
    entry_type VARCHAR(30) NOT NULL CHECK (entry_type IN ('RESERVE', 'RELEASE', 'CONFIRM', 'ADJUST')),
    quantity NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    balance_after NUMERIC(14, 3) NOT NULL CHECK (balance_after >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_quantity_ledger_source_lot ON quantity_ledger(source_lot_id);
CREATE INDEX IF NOT EXISTS idx_quantity_ledger_allocation ON quantity_ledger(allocation_id);
CREATE INDEX IF NOT EXISTS idx_quantity_ledger_entry_type ON quantity_ledger(entry_type);
CREATE INDEX IF NOT EXISTS idx_quantity_ledger_created_at ON quantity_ledger(created_at);

-- 6. Purchase Evidence Table
CREATE TABLE IF NOT EXISTS purchase_evidence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    procurement_id UUID NOT NULL REFERENCES procurements(id) ON DELETE CASCADE,
    document_id UUID NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_purchase_evidence_procurement ON purchase_evidence(procurement_id);
CREATE INDEX IF NOT EXISTS idx_purchase_evidence_document ON purchase_evidence(document_id);
