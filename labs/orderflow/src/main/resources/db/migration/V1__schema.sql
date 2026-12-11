CREATE TABLE inventory (
 sku varchar(64) PRIMARY KEY,
 available integer NOT NULL CHECK (available >= 0)
);
CREATE TABLE orders (
 id uuid PRIMARY KEY,
 sku varchar(64) NOT NULL,
 quantity integer NOT NULL CHECK (quantity > 0)
);
INSERT INTO inventory(sku,available) VALUES ('demo',10);
