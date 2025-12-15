package com.zaeemrashid.order_service.consumer;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.core.cql.BoundStatement;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.zaeemrashid.order_service.constants.CassandraConstants;
import com.zaeemrashid.order_service.constants.CassandraQueries;
import com.zaeemrashid.order_service.constants.KafkaConstants;
import com.zaeemrashid.order_service.dto.ReservationOutcome;
import com.zaeemrashid.order_service.event.OrderCreatedEvent;

/**
 * Consumes order-created events published to Kafka.
 * Currently logs the received event payload.
 */
@Component
public class OrderEventConsumer {

    private final CqlSession session;
<<<<<<< HEAD
    private final PreparedStatement selectInventoryByProductStmt;
    private final PreparedStatement allocateInventoryStmt;
    private final PreparedStatement setReservationStatusStmt;
    private final PreparedStatement setReservationQuantityStmt;
    private final PreparedStatement claimReservationStmt;
=======
    PreparedStatement selectInventoryByProductStmt;
    PreparedStatement allocateInventoryStmt;
    PreparedStatement setReservationStatusStmt;
    PreparedStatement setReservationQuantityStmt;
>>>>>>> 842b7e8 (chore: refactor OrderEventConsumer and decoupled dependant functions)

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    public OrderEventConsumer(CqlSession session) {
        this.session = session;
<<<<<<< HEAD
        this.selectInventoryByProductStmt = session.prepare(CassandraQueries.SELECT_INVENTORY_BY_PRODUCT);
        this.allocateInventoryStmt = session.prepare(CassandraQueries.UPDATE_INVENTORY_ALLOCATION);
        this.setReservationStatusStmt = session.prepare(CassandraQueries.UPDATE_RESERVATION_STATUS);
        this.setReservationQuantityStmt = session.prepare(CassandraQueries.UPDATE_RESERVATION_QUANTITY);
        this.claimReservationStmt = session.prepare(CassandraQueries.INSERT_RESERVATION_CLAIM_IF_NOT_EXISTS);
=======
        this.selectInventoryByProductStmt = session.prepare(
                "SELECT available_quantity, reserved_quantity FROM order_processing.inventory_by_product WHERE product_id = ?");
        this.allocateInventoryStmt = session.prepare(
                "UPDATE inventory_by_product " +
                        "SET reserved_quantity = ?, " +
                        "available_quantity = ?, " +
                        "updated_at = toTimestamp(now()) " +
                        "WHERE product_id = ? ");

        this.setReservationStatusStmt = session.prepare(
                "UPDATE reservations_by_order " +
                        "SET status = ?, " +
                        "updated_at = toTimestamp(now()) " +
                        "WHERE order_id = ? ");

        this.setReservationQuantityStmt = session.prepare(
                "UPDATE reservations_by_order " +
                        "SET reserved_quantity = ?, " +
                        "updated_at = toTimestamp(now()) " +
                        "WHERE order_id = ? ");
>>>>>>> 842b7e8 (chore: refactor OrderEventConsumer and decoupled dependant functions)
    }

    /**
     * Handles OrderCreatedEvent messages from the order-created topic.
     * 
     * @param oEvent event payload containing order creation details
     */
    @KafkaListener(topics = KafkaConstants.ORDER_CREATED, groupId = KafkaConstants.ORDER_CREATED_GROUP)
    public void handleOrderCreated(OrderCreatedEvent oEvent) {

        String orderId = oEvent.orderId().toString();
        String productId = oEvent.productId();
        int requestedQuantity = oEvent.quantity();
        Instant occurredAt = oEvent.occurredAt();

        if (!tryClaimOrder(orderId, productId, requestedQuantity, occurredAt)) {
            // log duplicate and return
            log.warn("Duplicate order event ignored. orderId={}, productId={}, quantity={}", orderId, productId,
                    requestedQuantity);
            return;
        }
        // claimOrder(orderId, productId, requestedQuantity);
        ReservationOutcome outcome = processReservation(orderId, productId, requestedQuantity);
        log.info("ORDER OUTCOME : {}", outcome);
    }

    private boolean tryClaimOrder(String orderId, String productId, int requestedQuantity, Instant occurredAt) {
        BoundStatement statement = claimReservationStmt.bind(orderId, productId, requestedQuantity, 0,
                CassandraConstants.PROCESSING, occurredAt);
        ResultSet result = session.execute(statement);
        Row row = result.one();

        boolean applied = row != null && Boolean.TRUE.equals(row.getBoolean("[applied]"));
        return applied;
    }

    private ReservationOutcome processReservation(String orderId, String productId, int requestedQuantity) {
        Row productInfo = getProductById(productId);

        if (productInfo == null) {
            log.warn("Product ID does not exist in inventory : productId={}", productId);
            updateReservationsStatus(orderId, CassandraConstants.REJECTED_INVALID_PRODUCT);
            return ReservationOutcome.REJECTED_INVALID_PRODUCT;
        }
        int available = productInfo.getInt("available_quantity");

        if (available < requestedQuantity) {
            log.warn("INSUFFICIENT_INVENTORY FOR ORDER_ID={}: Requested={}, Available={}", orderId, requestedQuantity,
                    available);
            updateReservationsStatus(orderId, CassandraConstants.REJECTED_INSUFFICIENT_INVENTORY);
            return ReservationOutcome.REJECTED_INSUFFICIENT_INVENTORY;
        }

        int newAvailable = available - requestedQuantity;
        int newReserved = productInfo.getInt("reserved_quantity") + requestedQuantity;

        reserveInventory(productId, newAvailable, newReserved);

        updateReservationsStatus(orderId, CassandraConstants.RESERVED);
        updateReservationsQuantity(orderId, requestedQuantity);
        return ReservationOutcome.RESERVED;
    }

    private Row getProductById(String productId) {
        BoundStatement statement = selectInventoryByProductStmt.bind(productId);
        ResultSet result = session.execute(statement);
        return result.one();
    }

    private void reserveInventory(String productId, int available, int reserved) {
        BoundStatement statement = allocateInventoryStmt.bind(reserved, available, productId);
        session.execute(statement);
    }

    private void updateReservationsStatus(String orderId, String status) {
        BoundStatement statement = setReservationStatusStmt.bind(status, orderId);
        session.execute(statement);
    }

    private void updateReservationsQuantity(String orderId, int quantity) {
        BoundStatement statement = setReservationQuantityStmt.bind(quantity, orderId);
        session.execute(statement);
    }
}
