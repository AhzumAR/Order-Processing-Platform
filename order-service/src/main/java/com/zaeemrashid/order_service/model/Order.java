package com.zaeemrashid.order_service.model;

import java.util.UUID;

public class Order {

    private final UUID id;
    private final String productId;
    private int quantity;

    public Order(String productId, int quantity){

        this.id = UUID.randomUUID();
        this.productId = productId;
        this.quantity = quantity;
    }

    public UUID getId(){return this.id;}
    public String getProductId(){return this.productId;}
    public int getQuantity(){return this.quantity;}

    public void setQuantity(int quantity){this.quantity = quantity;}
}
