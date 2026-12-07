package com.quickkart.web;

import com.quickkart.model.Order;
import com.quickkart.model.OrderStatus;
import com.quickkart.model.Product;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    // ---- requests ----
    public record OrderItemReq(@NotNull Long productId, @Min(1) @Max(50) int quantity) {}

    public record CreateOrderRequest(@NotBlank String customerName,
                                     @NotEmpty @Valid List<OrderItemReq> items) {}

    public record StatusRequest(@NotNull OrderStatus status) {}

    public record CreateProductRequest(@NotBlank String name,
                                       @NotBlank String category,
                                       String emoji,
                                       @NotNull @DecimalMin("1") BigDecimal price,
                                       @Min(0) int stock) {}

    // ---- responses ----
    public record ItemDto(Long productId, String productName, int quantity,
                          BigDecimal unitPrice, BigDecimal lineTotal) {}

    public record OrderDto(Long id, String customerName, OrderStatus status,
                           BigDecimal subtotal, BigDecimal discount, int discountPercent,
                           BigDecimal total, Instant createdAt,
                           List<ItemDto> items, List<OrderStatus> nextStatuses) {
        public static OrderDto from(Order o) {
            List<ItemDto> items = o.getItems().stream()
                    .map(i -> new ItemDto(i.getProductId(), i.getProductName(), i.getQuantity(),
                            i.getUnitPrice(), i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()))))
                    .toList();
            return new OrderDto(o.getId(), o.getCustomerName(), o.getStatus(), o.getSubtotal(),
                    o.getDiscount(), o.getDiscountPercent(), o.getTotal(), o.getCreatedAt(),
                    items, o.getStatus().next());
        }
    }

    public record TopProduct(String name, int units) {}

    public record DayRevenue(String date, BigDecimal revenue) {}

    public record DashboardDto(long totalOrders, BigDecimal revenue, BigDecimal avgOrderValue,
                               long openOrders, Map<OrderStatus, Long> byStatus,
                               List<TopProduct> topProducts, List<DayRevenue> last7Days,
                               List<Product> lowStock) {}
}
