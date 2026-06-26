package com.flashsale.order.repository;

import com.flashsale.order.entity.Order;
import com.flashsale.order.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserId(Long userId);
    Optional<Order> findByIdempotencyKey(String idempotencyKey);
    boolean existsByUserIdAndProductIdAndStatusIn(Long userId, Long productId, List<OrderStatus> statuses);
    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, LocalDateTime time);
}
