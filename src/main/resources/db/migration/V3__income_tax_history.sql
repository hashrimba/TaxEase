CREATE TABLE tax_calculations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    financial_year VARCHAR(7) NOT NULL,
    gross_salary DECIMAL(19,2) NOT NULL,
    other_income DECIMAL(19,2) NOT NULL,
    total_income DECIMAL(19,2) NOT NULL,
    taxable_income DECIMAL(19,2) NOT NULL,
    slab_tax DECIMAL(19,2) NOT NULL,
    rebate DECIMAL(19,2) NOT NULL,
    tax_after_rebate DECIMAL(19,2) NOT NULL,
    cess DECIMAL(19,2) NOT NULL,
    total_tax DECIMAL(19,2) NOT NULL,
    monthly_tds DECIMAL(19,2) NOT NULL,
    effective_tax_rate DECIMAL(9,2) NOT NULL,
    calculated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_tax_calculation_owner FOREIGN KEY (owner_id) REFERENCES app_users(id)
);

CREATE INDEX idx_tax_calculation_owner_time ON tax_calculations (owner_id, calculated_at);
CREATE TABLE tax_calculation_slabs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    calculation_id BIGINT NOT NULL,
    slab_order INT NOT NULL,
    from_income DECIMAL(19,2) NOT NULL,
    to_income DECIMAL(19,2) NULL,
    rate DECIMAL(5,2) NOT NULL,
    tax DECIMAL(19,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_tax_slab_calculation FOREIGN KEY (calculation_id) REFERENCES tax_calculations(id),
    CONSTRAINT uq_tax_slab_order UNIQUE (calculation_id, slab_order)
);
