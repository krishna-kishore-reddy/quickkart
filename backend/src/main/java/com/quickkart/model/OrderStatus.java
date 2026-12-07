package com.quickkart.model;

import java.util.List;

/** Order lifecycle: PLACED -> PACKED -> SHIPPED -> DELIVERED (cancel allowed before shipping). */
public enum OrderStatus {
    PLACED, PACKED, SHIPPED, DELIVERED, CANCELLED;

    public List<OrderStatus> next() {
        return switch (this) {
            case PLACED -> List.of(PACKED, CANCELLED);
            case PACKED -> List.of(SHIPPED, CANCELLED);
            case SHIPPED -> List.of(DELIVERED);
            default -> List.of();
        };
    }
}
