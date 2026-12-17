CREATE TABLE invoices (
    id BIGINT NOT NULL AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    invoice_number VARCHAR(20) NOT NULL,
    seller_state_code VARCHAR(2) NOT NULL,
    customer_name VARCHAR(100) NOT NULL,
    customer_state_code VARCHAR(2) NOT NULL,
    invoice_date DATE NOT NULL,
    status VARCHAR(12) NOT NULL,
    sub_total DECIMAL(19,2) NOT NULL,
    total_cgst DECIMAL(19,2) NOT NULL,
    total_sgst DECIMAL(19,2) NOT NULL,
    total_igst DECIMAL(19,2) NOT NULL,
    grand_total DECIMAL(19,2) NOT NULL,
    round_off DECIMAL(19,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_invoice_owner FOREIGN KEY (owner_id) REFERENCES app_users(id),
    CONSTRAINT uk_invoice_owner_number UNIQUE (owner_id, invoice_number),
    CONSTRAINT chk_invoice_status CHECK (status IN ('DRAFT', 'ISSUED', 'PAID', 'CANCELLED'))
);

CREATE INDEX idx_invoice_owner_date ON invoices (owner_id, invoice_date);
CREATE INDEX idx_invoice_owner_status_date ON invoices (owner_id, status, invoice_date);

CREATE TABLE invoice_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    invoice_id BIGINT NOT NULL,
    sort_order INT NOT NULL,
    description VARCHAR(250) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(19,2) NOT NULL,
    gst_rate DECIMAL(5,2) NOT NULL,
    discount_percent DECIMAL(5,2) NOT NULL,
    line_amount DECIMAL(19,2) NOT NULL,
    discount_amount DECIMAL(19,2) NOT NULL,
    taxable_value DECIMAL(19,2) NOT NULL,
    gst_amount DECIMAL(19,2) NOT NULL,
    cgst DECIMAL(19,2) NOT NULL,
    sgst DECIMAL(19,2) NOT NULL,
    igst DECIMAL(19,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_invoice_items_invoice FOREIGN KEY (invoice_id) REFERENCES invoices(id),
    CONSTRAINT uk_invoice_item_order UNIQUE (invoice_id, sort_order),
    CONSTRAINT chk_invoice_item_quantity CHECK (quantity > 0),
    CONSTRAINT chk_invoice_item_gst_rate CHECK (gst_rate IN (0, 5, 12, 18, 28)),
    CONSTRAINT chk_invoice_item_discount CHECK (discount_percent BETWEEN 0 AND 100)
);

CREATE TABLE invoice_counters (
    id BIGINT NOT NULL AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    financial_year VARCHAR(7) NOT NULL,
    next_sequence INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_counter_owner FOREIGN KEY (owner_id) REFERENCES app_users(id),
    CONSTRAINT uk_invoice_counter_owner_year UNIQUE (owner_id, financial_year),
    CONSTRAINT chk_invoice_counter_next_sequence CHECK (next_sequence BETWEEN 1 AND 10000)
);
