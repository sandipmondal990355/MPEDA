-- query_definition documents the controlled source of each report (the SQL itself lives in the service code,
-- so no SQL text from the database is ever executed).
INSERT INTO report_definitions (report_code, name, query_definition) VALUES
 ('TRACEABILITY',     'Traceability report',        'Latest traceability_snapshots row for the lot + audit_events timeline of the lot'),
 ('CATCH',            'Catch report',               'audit_events: entity_type=CATCH_RECORD, action=CREATED; after_data{vesselId,speciesId,quantity,unit}'),
 ('PROCUREMENT',      'Procurement report',         'audit_events: entity_type=PROCUREMENT, action=CREATED; after_data{buyerId,sellerId,lotId,quantity,unit,amount}'),
 ('TRANSPORT',        'Transport report',           'audit_events: entity_type=SHIPMENT; after_data{plantId,status,vehicleId}'),
 ('MPEDA_SUBMISSIONS','MPEDA submission report',    'audit_events: entity_type=MPEDA_SUBMISSION, latest event per entity; after_data{status,referenceNo,lotId}'),
 ('QUANTITY_BALANCE', 'Quantity balance report',    'audit_events: entity_type=QUANTITY_LEDGER, action CREDIT/DEBIT; after_data{sourceId,speciesId,quantity}');
