package com.zaeemrashid.order_service.repository.projection;

public record InventorySnapshot(String productId, int availableQuantity, int reservedQuantity) {

}
