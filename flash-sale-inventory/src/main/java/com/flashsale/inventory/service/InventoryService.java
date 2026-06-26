package com.flashsale.inventory.service;

public interface InventoryService {
    boolean reserve(Long productId, int quantity);
    void release(Long productId, int quantity);
}
