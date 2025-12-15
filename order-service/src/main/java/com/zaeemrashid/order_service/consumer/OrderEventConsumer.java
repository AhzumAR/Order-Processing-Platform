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
    private final PreparedStatement selectInventoryByProductStmt;
    private final PreparedStatement allocateInventoryStmt;
    private final PreparedStatement setReservationStatusStmt;
    private final PreparedStatement setReservationQuantityStmt;
    private final PreparedStatement claimReservationStmt;

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    public OrderEventConsumer(CqlSession session) {
        this.session = session;
        this.selectInventoryByProductStmt = session.prepare(CassandraQueries.SELECT_INVENTORY_BY_PRODUCT);
        this.allocateInventoryStmt = session.prepare(CassandraQueries.UPDATE_INVENTORY_IF_MATCHES);
        this.setReservationStatusStmt = session.prepare(CassandraQueries.UPDATE_RESERVATION_STATUS);
        this.setReservationQuantityStmt = session.prepare(CassandraQueries.UPDATE_RESERVATION_QUANTITY);
        this.claimReservationStmt = session.prepare(CassandraQueries.INSERT_RESERVATION_CLAIM_IF_NOT_EXISTS);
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
        int totalAttempts = 3;
        for (int attempt = 1; attempt <= totalAttempts; attempt++) {
            log.info("Reserving order attempt={} for order={}", attempt, orderId);

            Row productInfo = getProductById(productId);
            if (productInfo == null) {
                log.warn("Product ID does not exist in inventory : productId={}", productId);
                updateReservationsStatus(orderId, CassandraConstants.REJECTED_INVALID_PRODUCT);
                return ReservationOutcome.REJECTED_INVALID_PRODUCT;
            }

            int oldAvailable = productInfo.getInt("available_quantity");
            int oldReserved = productInfo.getInt("reserved_quantity");

            if (oldAvailable < requestedQuantity) {
                log.warn("INSUFFICIENT_INVENTORY FOR ORDER_ID={}: Requested={}, Available={}", orderId,
                        requestedQuantity,
                        oldAvailable);
                updateReservationsStatus(orderId, CassandraConstants.REJECTED_INSUFFICIENT_INVENTORY);
                return ReservationOutcome.REJECTED_INSUFFICIENT_INVENTORY;
            }

            boolean applied = reserveInventory(productId, oldAvailable, oldReserved, requestedQuantity);
            if (applied) {
                updateReservationsStatus(orderId, CassandraConstants.RESERVED);
                updateReservationsQuantity(orderId, requestedQuantity);
                return ReservationOutcome.RESERVED;
            }
        }
        log.warn("Reservation attempts faild after {} attempts for product={} | order={}", totalAttempts, productId,
                orderId);
        updateReservationsStatus(orderId, CassandraConstants.REJECTED_ATTEMPTS);
        return ReservationOutcome.REJECTED_FAILED_ATTEMPTS;
    }

    private Row getProductById(String productId) {
        BoundStatement statement = selectInventoryByProductStmt.bind(productId);
        ResultSet result = session.execute(statement);
        return result.one();
    }

    private boolean reserveInventory(String productId, int oldAvailable, int oldReserved, int requestedQuantity) {
        int newAvailable = oldAvailable - requestedQuantity;
        int newReserved = oldReserved + requestedQuantity;
        BoundStatement statement = allocateInventoryStmt.bind(newReserved, newAvailable, productId, oldAvailable,
                oldReserved);
        ResultSet result = session.execute(statement);
        Row row = result.one();
        return row != null && Boolean.TRUE.equals(row.getBoolean("[applied]"));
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
