ALTER TABLE invoice_item ADD COLUMN category_id bigint;
UPDATE invoice_item ii SET category_id = p.category_id FROM product p WHERE ii.product_id = p.id;
ALTER TABLE invoice_item ALTER COLUMN category_id SET NOT NULL;
ALTER TABLE invoice_item ADD CONSTRAINT fk_invoice_item__category_id FOREIGN KEY (category_id) REFERENCES product_category (id);
