ALTER TABLE ledger ADD CONSTRAINT ux_ledger__invoice_id UNIQUE (invoice_id);
ALTER TABLE ledger ADD CONSTRAINT ux_ledger__voucher_id UNIQUE (voucher_id);
ALTER TABLE ledger ADD CONSTRAINT ux_ledger__reference_ledger_id__entry_type UNIQUE (reference_ledger_id, entry_type);
