CREATE TABLE invoices (
    id BIGSERIAL PRIMARY KEY,
    invoice_number VARCHAR(50) NOT NULL UNIQUE,
    party_id BIGINT NOT NULL,
    invoice_date TIMESTAMP NOT NULL,
    total_amount DECIMAL(15,2),
    total_gst DECIMAL(15,2),
    grand_total DECIMAL(15,2),
    CONSTRAINT fk_invoices_party FOREIGN KEY (party_id) REFERENCES parties(id)
);

CREATE TABLE invoice_line_items (
    id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(15,2),
    gst_amount DECIMAL(15,2),
    total_price DECIMAL(15,2),
    CONSTRAINT fk_line_items_invoice FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE,
    CONSTRAINT fk_line_items_item FOREIGN KEY (item_id) REFERENCES items(id)
);
