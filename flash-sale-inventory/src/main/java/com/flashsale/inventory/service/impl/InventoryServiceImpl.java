package com.flashsale.inventory.service.impl;

import com.flashsale.inventory.entity.FlashSaleProduct;
import com.flashsale.inventory.repository.FlashSaleProductRepository;
import com.flashsale.inventory.service.InventoryService;
import com.flashsale.shared.exception.OutOfStockException;
import com.flashsale.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final FlashSaleProductRepository productRepository;
    private final StringRedisTemplate redisTemplate;

    @Override
    @Transactional
    public boolean reserve(Long productId, int quantity) {
        log.info("Attempting to reserve {} stock for product ID: {}", quantity, productId);
        String redisKey = "flash-sale:product:" + productId + ":stock";

        // 1. Initialize Redis stock if key is absent
        Boolean keyExists = redisTemplate.hasKey(redisKey);
        if (Boolean.FALSE.equals(keyExists)) {
            FlashSaleProduct product = productRepository.findById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Flash sale product not found with ID " + productId));
            log.info("Initializing stock for product {} in Redis with value {}", productId, product.getStock());
            redisTemplate.opsForValue().setIfAbsent(redisKey, String.valueOf(product.getStock()));
        }

        // 2. Perform atomic decrement
        Long remainingStock = redisTemplate.opsForValue().decrement(redisKey, quantity);
        if (remainingStock == null || remainingStock < 0) {
            // Revert the decrement
            redisTemplate.opsForValue().increment(redisKey, quantity);
            log.warn("Atomic reservation failed. Insufficient Redis stock for product ID: {}", productId);
            throw new OutOfStockException("Insufficient stock in Redis for product ID: " + productId);
        }

        log.info("Successfully reserved stock in Redis. Remaining stock: {}", remainingStock);

        // 3. Update PostgreSQL database stock within transaction to keep consistency
        FlashSaleProduct product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Flash sale product not found with ID " + productId));
        
        if (product.getStock() < quantity) {
            // Revert Redis reservation since DB is out of sync
            redisTemplate.opsForValue().increment(redisKey, quantity);
            log.error("Database stock is out of sync with Redis. DB stock: {}, Requested: {}", product.getStock(), quantity);
            throw new OutOfStockException("Insufficient stock in DB for product ID: " + productId);
        }

        product.setStock(product.getStock() - quantity);
        productRepository.save(product);
        log.info("Updated product ID: {} stock in database to: {}", productId, product.getStock());

        return true;
    }

    @Override
    @Transactional
    public void release(Long productId, int quantity) {
        log.info("Attempting to release {} stock for product ID: {}", quantity, productId);
        String redisKey = "flash-sale:product:" + productId + ":stock";

        // 1. Initialize Redis key if absent before incrementing
        Boolean keyExists = redisTemplate.hasKey(redisKey);
        if (Boolean.FALSE.equals(keyExists)) {
            FlashSaleProduct product = productRepository.findById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Flash sale product not found with ID " + productId));
            redisTemplate.opsForValue().set(redisKey, String.valueOf(product.getStock()));
        }

        // 2. Increment Redis stock
        Long releasedStock = redisTemplate.opsForValue().increment(redisKey, quantity);
        log.info("Released stock in Redis. Current stock: {}", releasedStock);

        // 3. Update database stock
        FlashSaleProduct product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Flash sale product not found with ID " + productId));
        
        product.setStock(product.getStock() + quantity);
        productRepository.save(product);
        log.info("Updated product ID: {} stock in database to: {}", productId, product.getStock());
    }
}
