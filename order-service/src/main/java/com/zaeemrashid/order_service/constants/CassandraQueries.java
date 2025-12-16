package com.zaeemrashid.order_service.constants;

public class CassandraQueries {

        private CassandraQueries() {
        }

        public static final String SELECT_INVENTORY_BY_PRODUCT = "SELECT available_quantity, reserved_quantity FROM order_processing.inventory_by_product WHERE product_id = ?";

        public static final String UPDATE_INVENTORY_ALLOCATION = "UPDATE order_processing.inventory_by_product " +
                        "SET reserved_quantity = ?, " +
                        "available_quantity = ?, " +
                        "updated_at = toTimestamp(now()) " +
                        "WHERE product_id = ? ";

        public static final String UPDATE_RESERVATION_STATUS = "UPDATE order_processing.reservations_by_order " +
                        "SET status = ?, " +
                        "updated_at = toTimestamp(now()) " +
                        "WHERE order_id = ? ";

        public static final String UPDATE_RESERVATION_QUANTITY = "UPDATE order_processing.reservations_by_order " +
                        "SET reserved_quantity = ?, " +
                        "updated_at = toTimestamp(now()) " +
                        "WHERE order_id = ? ";

        public static final String INSERT_RESERVATION_CLAIM_IF_NOT_EXISTS = "INSERT INTO order_processing.reservations_by_order "
                        +
                        "(order_id, product_id, requested_quantity, reserved_quantity, status, created_at, updated_at) "
                        +
                        "VALUES (?, ?, ?, ?, ?, ?, toTimestamp(now())) IF NOT EXISTS";

        public static final String UPDATE_INVENTORY_IF_MATCHES = "UPDATE order_processing.inventory_by_product " +
                        "SET reserved_quantity = ?, " +
                        "available_quantity = ?, " +
                        "updated_at = toTimestamp(now()) " +
                        "WHERE product_id = ? " +
                        "IF available_quantity = ? AND reserved_quantity = ?";

        public static final String SELECT_ORDER_BY_ID = "SELECT * FROM order_processing.orders_by_id WHERE order_id = ?";

        public static final String UPDATE_ORDER_STATUS = "UPDATE order_processing.orders_by_id " + "SET status = ?, "
                        + "updated_at = toTimestamp(now()) " + "WHERE order_id = ?";

        public static final String INSERT_ORDER = "INSERT INTO order_processing.orders_by_id "
                        + "(order_id, created_at, product_id, quantity, status, updated_at) "
                        + "VALUES (?, ?, ?, ?, ?, toTimestamp(now())) IF NOT EXISTS";
}
