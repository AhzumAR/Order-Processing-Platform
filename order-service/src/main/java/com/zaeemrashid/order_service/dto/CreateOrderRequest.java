package com.zaeemrashid.order_service.dto;

/**
 * Request payload used to create a new order.
 * Contains the minimum data required by the API layer.
 */
public class CreateOrderRequest {

    private String productId;
    private int quantity;

    public CreateOrderRequest() {
    }

    /**
     * Sets the requested quantity.
     *
     * @param quantity requested unit count; expected to be greater than zero.
     *                 Validation for postive quantity will be implemented
     */
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public String getProductId() {
        return this.productId;
    }

    public int getQuantity() {
        return this.quantity;
    }
}
