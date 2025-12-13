package com.zaeemrashid.order_service.model;

import java.util.UUID;

/**
 * Domain model representing a customer order in the order service.
 * The order ID and product ID are immutable after creation.
 * Quantity may be updated as business rules allow.
 */
public class Order {

    private final UUID id;
    private final String productId;
    private int quantity;

    /**
     * Creates a new order instance with a generated unique ID.
     * 
     * @param productId identifier of the product being ordered
     * @param quantity  number of units requested for the order
     */
    public Order(String productId, int quantity) {

        this.id = createUuid();
        this.productId = productId;
        this.quantity = quantity;
    }

    public UUID getId() {
        return this.id;
    }

    /**
     * Generates a unique identifier for a new order.
     * 
     * @return newly generated order ID
     */
    private UUID createUuid() {
        return UUID.randomUUID();
    }

    public String getProductId() {
        return this.productId;
    }

    public int getQuantity() {
        return this.quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
