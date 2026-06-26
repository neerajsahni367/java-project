package com.flashsale.inventory;

import com.flashsale.inventory.entity.FlashSaleProduct;
import com.flashsale.inventory.repository.FlashSaleProductRepository;
import com.flashsale.inventory.service.impl.InventoryServiceImpl;
import com.flashsale.shared.exception.OutOfStockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {

    @Mock
    private FlashSaleProductRepository productRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    private FlashSaleProduct product;

    @BeforeEach
    void setUp() {
        product = FlashSaleProduct.builder()
                .id(1L)
                .name("Flash Product")
                .price(BigDecimal.valueOf(99.99))
                .stock(10)
                .startTime(LocalDateTime.now().minusMinutes(10))
                .endTime(LocalDateTime.now().plusMinutes(10))
                .build();
    }

    @Test
    void testReserve_Success() {
        when(redisTemplate.hasKey(any(String.class))).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.decrement(any(String.class), eq(2L))).thenReturn(8L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        boolean result = inventoryService.reserve(1L, 2);

        assertTrue(result);
        verify(productRepository, times(1)).save(product);
    }

    @Test
    void testReserve_OutOfStock() {
        when(redisTemplate.hasKey(any(String.class))).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.decrement(any(String.class), eq(20L))).thenReturn(-10L);

        assertThrows(OutOfStockException.class, () -> inventoryService.reserve(1L, 20));
        verify(valueOperations, times(1)).increment(any(String.class), eq(20L));
    }
}
