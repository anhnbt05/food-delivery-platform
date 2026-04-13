package com.fooddelivery.order.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateOrderRequest {

    @NotNull(message = "Restaurant ID is required")
    private UUID restaurantId;

    @NotNull(message = "Delivery address is required")
    private Map<String, Object> deliveryAddress;

    @NotNull(message = "Items are required")
    private List<OrderItemRequest> items;

    private String specialInstructions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemRequest {
        private String itemId;
        private String name;
        private Integer quantity;
        private BigDecimal price;
    }
}
