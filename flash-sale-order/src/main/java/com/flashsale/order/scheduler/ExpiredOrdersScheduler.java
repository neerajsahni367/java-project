package com.flashsale.order.scheduler;

import com.flashsale.inventory.service.InventoryService;
import com.flashsale.order.entity.Order;
import com.flashsale.order.entity.OrderStatus;
import com.flashsale.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiredOrdersScheduler {

    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;

    /**
     * Periodically scans for PENDING orders that have exceeded the 5-minute checkout window.
     * Cancels the orders in the database and releases their reserved stock back to Redis and Postgres.
     */
    @Scheduled(fixedRate = 10000) // check every 10 seconds for responsive testing
    @Transactional
    public void cancelExpiredOrders() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(5);
        List<Order> expiredOrders = orderRepository.findByStatusAndCreatedAtBefore(OrderStatus.PENDING, cutoff);

        if (!expiredOrders.isEmpty()) {
            log.info("Found {} expired pending orders to cancel.", expiredOrders.size());
            for (Order order : expiredOrders) {
                log.info("Expiring order ID: {}, product ID: {}, quantity: {}", 
                        order.getId(), order.getProductId(), order.getQuantity());
                
                // 1. Mark order as CANCELLED
                order.setStatus(OrderStatus.CANCELLED);
                order.setUpdatedAt(LocalDateTime.now());
                orderRepository.save(order);

                // 2. Release inventory back to Redis and DB
                try {
                    inventoryService.release(order.getProductId(), order.getQuantity());
                    log.info("Released stock for expired order ID: {}", order.getId());
                } catch (Exception e) {
                    log.error("Failed to release inventory for order ID: {}. Error: {}", 
                            order.getId(), e.getMessage(), e);
                }
            }
        }
    }
}
