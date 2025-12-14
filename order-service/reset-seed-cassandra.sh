#!/usr/bin/env bash
set -euo pipefail
docker compose exec -T cassandra cqlsh <<'SQL'
USE order_processing;

TRUNCATE inventory_by_product;
TRUNCATE reservations_by_order;

INSERT INTO inventory_by_product (product_id, available_quantity, reserved_quantity, updated_at)
VALUES ('P-RED-SHOE', 20, 0, toTimestamp(now()));

INSERT INTO inventory_by_product (product_id, available_quantity, reserved_quantity, updated_at)
VALUES ('P-BLUE-HAT', 2, 1, toTimestamp(now()));

INSERT INTO inventory_by_product (product_id, available_quantity, reserved_quantity, updated_at)
VALUES ('P-GREEN-BAG', 0, 0, toTimestamp(now()));

SELECT * FROM inventory_by_product;
SELECT * FROM reservations_by_order;
SQL
