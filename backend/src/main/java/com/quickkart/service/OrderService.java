package com.quickkart.service;

import com.quickkart.model.*;
import com.quickkart.repo.OrderRepository;
import com.quickkart.repo.ProductRepository;
import com.quickkart.web.Dtos.CreateOrderRequest;
import com.quickkart.web.Dtos.OrderDto;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final ProductRepository products;
    private final EventService events;

    public OrderService(OrderRepository orders, ProductRepository products, EventService events) {
        this.orders = orders;
        this.products = products;
        this.events = events;
    }

    /** Tiered discount: 5% from 2000, 10% from 5000, 15% from 10000. */
    static int discountPercent(BigDecimal subtotal) {
        if (subtotal.compareTo(BigDecimal.valueOf(10000)) >= 0) return 15;
        if (subtotal.compareTo(BigDecimal.valueOf(5000)) >= 0) return 10;
        if (subtotal.compareTo(BigDecimal.valueOf(2000)) >= 0) return 5;
        return 0;
    }

    @Transactional
    public OrderDto placeOrder(CreateOrderRequest req) {
        // merge duplicate lines of the same product
        Map<Long, Integer> wanted = new LinkedHashMap<>();
        req.items().forEach(i -> wanted.merge(i.productId(), i.quantity(), Integer::sum));

        Order order = new Order();
        order.setCustomerName(req.customerName().trim());
        order.setStatus(OrderStatus.PLACED);

        BigDecimal subtotal = BigDecimal.ZERO;
        // lock rows in id order -> no deadlocks between concurrent orders
        for (Map.Entry<Long, Integer> e : new TreeMap<>(wanted).entrySet()) {
            Product p = products.findForUpdate(e.getKey())
                    .orElseThrow(() -> ApiException.notFound("Product " + e.getKey() + " not found"));
            if (p.getStock() < e.getValue()) {
                throw ApiException.conflict(p.getStock() == 0
                        ? p.getName() + " is out of stock"
                        : "Only " + p.getStock() + " left for " + p.getName());
            }
            p.setStock(p.getStock() - e.getValue());

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProductId(p.getId());
            item.setProductName(p.getName());
            item.setQuantity(e.getValue());
            item.setUnitPrice(p.getPrice());
            order.getItems().add(item);

            subtotal = subtotal.add(p.getPrice().multiply(BigDecimal.valueOf(e.getValue())));
        }

        int pct = discountPercent(subtotal);
        BigDecimal discount = subtotal.multiply(BigDecimal.valueOf(pct))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        order.setSubtotal(subtotal);
        order.setDiscountPercent(pct);
        order.setDiscount(discount);
        order.setTotal(subtotal.subtract(discount));

        OrderDto dto = OrderDto.from(orders.save(order));
        events.publish("order-created", dto);
        return dto;
    }

    @Transactional
    public OrderDto updateStatus(Long id, OrderStatus next) {
        Order order = orders.findById(id).orElseThrow(() -> ApiException.notFound("Order " + id + " not found"));
        if (!order.getStatus().next().contains(next)) {
            throw ApiException.conflict("Cannot move order from " + order.getStatus() + " to " + next);
        }
        if (next == OrderStatus.CANCELLED) {
            // give the stock back
            for (OrderItem item : order.getItems()) {
                products.findForUpdate(item.getProductId())
                        .ifPresent(p -> p.setStock(p.getStock() + item.getQuantity()));
            }
        }
        order.setStatus(next);
        OrderDto dto = OrderDto.from(order);
        events.publish("order-updated", dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public OrderDto get(Long id) {
        return orders.findById(id).map(OrderDto::from)
                .orElseThrow(() -> ApiException.notFound("Order " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<OrderDto> list(OrderStatus status) {
        return orders.findAll(Sort.by(Sort.Direction.DESC, "createdAt", "id")).stream()
                .filter(o -> status == null || o.getStatus() == status)
                .map(OrderDto::from)
                .toList();
    }
}
