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
import com.zaeemrashid.order_service.repository.ReservationRepository;

/**
 * Consumes order-created events published to Kafka.
 * Currently logs the received event payload.
 */
@Component
public class OrderEventConsumer {

    private final CqlSession session;
    private final ReservationRepository reservationRepository;
    private final PreparedStatement selectInventoryByProductStmt;
    private final PreparedStatement allocateInventoryStmt;

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    public OrderEventConsumer(CqlSession session, ReservationRepository reservationRepository) {
        this.session = session;
        this.reservationRepository = reservationRepository;
        this.selectInventoryByProductStmt = session.prepare(CassandraQueries.SELECT_INVENTORY_BY_PRODUCT);
        this.allocateInventoryStmt = session.prepare(CassandraQueries.UPDATE_INVENTORY_IF_MATCHES);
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

    private ReservationOutcome processReservation(String orderId, String productId, int requestedQuantity) {
        int totalAttempts = 3;
        for (int attempt = 1; attempt <= totalAttempts; attempt++) {
            log.info("Reserving order attempt={} for order={}", attempt, orderId);

            Row productInfo = getProductById(productId);
            if (productInfo == null) {
                log.warn("Product ID does not exist in inventory : productId={}", productId);
                updateReservationStatus(orderId, CassandraConstants.REJECTED_INVALID_PRODUCT);
                return ReservationOutcome.REJECTED_INVALID_PRODUCT;
            }

            int oldAvailable = productInfo.getInt("available_quantity");
            int oldReserved = productInfo.getInt("reserved_quantity");

            if (oldAvailable < requestedQuantity) {
                log.warn("INSUFFICIENT_INVENTORY FOR ORDER_ID={}: Requested={}, Available={}", orderId,
                        requestedQuantity,
                        oldAvailable);
                updateReservationStatus(orderId, CassandraConstants.REJECTED_INSUFFICIENT_INVENTORY);
                return ReservationOutcome.REJECTED_INSUFFICIENT_INVENTORY;
            }

            boolean applied = reserveInventory(productId, oldAvailable, oldReserved, requestedQuantity);
            if (applied) {
                updateReservationStatus(orderId, CassandraConstants.RESERVED);
                updateReservationQuantity(orderId, requestedQuantity);
                return ReservationOutcome.RESERVED;
            }
        }
        log.warn("Reservation attempts faild after {} attempts for product={} | order={}", totalAttempts, productId,
                orderId);
        updateReservationStatus(orderId, CassandraConstants.REJECTED_ATTEMPTS);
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

    private boolean tryClaimOrder(String orderId, String productId, int requestedQuantity, Instant occurredAt) {
        return reservationRepository.claimReservation(orderId, productId, requestedQuantity, occurredAt);
    }

    private void updateReservationQuantity(String orderId, int quantity) {
        reservationRepository.updateReservationQuantity(orderId, quantity);
    }

    private void updateReservationStatus(String orderId, String status) {
        reservationRepository.updateReservationStatus(orderId, status);
    }
}
