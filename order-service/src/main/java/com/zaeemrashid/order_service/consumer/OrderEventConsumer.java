package com.zaeemrashid.order_service.consumer;

import java.time.Instant;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.zaeemrashid.order_service.constants.CassandraConstants;
import com.zaeemrashid.order_service.constants.KafkaConstants;
import com.zaeemrashid.order_service.dto.ReservationOutcome;
import com.zaeemrashid.order_service.event.OrderCreatedEvent;
import com.zaeemrashid.order_service.repository.InventoryRepository;
import com.zaeemrashid.order_service.repository.OrderRepository;
import com.zaeemrashid.order_service.repository.ReservationRepository;
import com.zaeemrashid.order_service.repository.projection.InventorySnapshot;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

/**
 * Consumes order-created events published to Kafka.
 * Currently logs the received event payload.
 */
@Component
public class OrderEventConsumer {

    private final ReservationRepository reservationRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final MeterRegistry meterRegistry;
    private final Timer reservationProcessingTimer;

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    public OrderEventConsumer(ReservationRepository reservationRepository, InventoryRepository inventoryRepository,
            OrderRepository oRepository, MeterRegistry meterRegistry) {
        this.reservationRepository = reservationRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = oRepository;
        this.meterRegistry = meterRegistry;
        this.reservationProcessingTimer = Timer.builder("order_reservation_processing_duration_seconds")
                .description("Time spent processing reservation outcomes")
                .register(meterRegistry);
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
        ReservationOutcome outcome = reservationProcessingTimer.record(
                () -> processReservation(orderId, productId, requestedQuantity));
        log.info("ORDER OUTCOME : {}", outcome);
    }

    private ReservationOutcome processReservation(String orderId, String productId, int requestedQuantity) {
        int totalAttempts = 3;
        for (int attempt = 1; attempt <= totalAttempts; attempt++) {
            log.debug("Reserving order attempt={} for order={}", attempt, orderId);

            Optional<InventorySnapshot> productOpt = getProductById(productId);
            if (productOpt.isEmpty()) {
                log.warn("Product ID does not exist in inventory : productId={}", productId);
                updateReservationStatus(orderId, CassandraConstants.REJECTED_INVALID_PRODUCT);
                updateOrderStatus(orderId, CassandraConstants.REJECTED);
                incrementOutcomeMetric(ReservationOutcome.REJECTED_INVALID_PRODUCT);
                return ReservationOutcome.REJECTED_INVALID_PRODUCT;
            }

            InventorySnapshot productInfo = productOpt.get();
            int oldAvailable = productInfo.availableQuantity();
            int oldReserved = productInfo.reservedQuantity();

            if (oldAvailable < requestedQuantity) {
                log.warn("INSUFFICIENT_INVENTORY FOR ORDER_ID={}: Requested={}, Available={}", orderId,
                        requestedQuantity,
                        oldAvailable);
                updateReservationStatus(orderId, CassandraConstants.REJECTED_INSUFFICIENT_INVENTORY);
                updateOrderStatus(orderId, CassandraConstants.REJECTED);
                incrementOutcomeMetric(ReservationOutcome.REJECTED_INSUFFICIENT_INVENTORY);
                return ReservationOutcome.REJECTED_INSUFFICIENT_INVENTORY;
            }

            boolean applied = reserveInventory(productId, oldAvailable, oldReserved, requestedQuantity);
            if (applied) {
                updateReservationStatus(orderId, CassandraConstants.RESERVED);
                updateOrderStatus(orderId, CassandraConstants.RESERVED);
                updateReservationQuantity(orderId, requestedQuantity);
                incrementOutcomeMetric(ReservationOutcome.RESERVED);
                return ReservationOutcome.RESERVED;
            }
        }
        log.warn("Reservation attempts failed after {} attempts for product={} | order={}", totalAttempts, productId,
                orderId);
        updateReservationStatus(orderId, CassandraConstants.REJECTED_ATTEMPTS);
        updateOrderStatus(orderId, CassandraConstants.REJECTED);
        incrementOutcomeMetric(ReservationOutcome.REJECTED_FAILED_ATTEMPTS);
        return ReservationOutcome.REJECTED_FAILED_ATTEMPTS;
    }

    private void incrementOutcomeMetric(ReservationOutcome outcome) {
        meterRegistry.counter(
                "order_reservation_outcome_total",
                "outcome",
                outcome.name().toLowerCase())
                .increment();
    }

    private Optional<InventorySnapshot> getProductById(String productId) {
        Optional<InventorySnapshot> snapshot = inventoryRepository.getProductById(productId);
        return snapshot;
    }

    private boolean reserveInventory(String productId, int oldAvailable, int oldReserved, int requestedQuantity) {
        int newAvailable = oldAvailable - requestedQuantity;
        int newReserved = oldReserved + requestedQuantity;
        return inventoryRepository.reserveInventory(productId, oldAvailable, oldReserved, newReserved, newAvailable);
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

    private void updateOrderStatus(String orderId, String status) {
        orderRepository.updateOrderStatus(orderId, status);
    }
}
