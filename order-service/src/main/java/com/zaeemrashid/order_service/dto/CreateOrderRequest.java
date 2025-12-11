package com.zaeemrashid.order_service.dto;

public class CreateOrderRequest {

    private String productId;
    private int quantity;

    public CreateOrderRequest(){}

    public void setQuantity(int quantity){
        this.quantity = quantity;
    }

    public void setProductId(String productId){
        this.productId = productId;
    }

    public String getProductId(){return this.productId;}
    public int getQuantity(){return this.quantity;}
}
